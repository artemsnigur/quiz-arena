package pt.isec.pd.quizarena.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.isec.pd.quizarena.dto.CreateRoomRequest;
import pt.isec.pd.quizarena.dto.JoinRoomRequest;
import pt.isec.pd.quizarena.dto.PaginatedRooms;
import pt.isec.pd.quizarena.dto.RoomMemberResponse;
import pt.isec.pd.quizarena.dto.RoomResponse;
import pt.isec.pd.quizarena.dto.SubjectResponse;
import pt.isec.pd.quizarena.entities.Enrollment;
import pt.isec.pd.quizarena.entities.Room;
import pt.isec.pd.quizarena.entities.RoomMember;
import pt.isec.pd.quizarena.entities.Subject;
import pt.isec.pd.quizarena.entities.User;
import pt.isec.pd.quizarena.events.EventBroadcaster;
import pt.isec.pd.quizarena.exceptions.ApiException;
import pt.isec.pd.quizarena.repositories.EnrollmentRepository;
import pt.isec.pd.quizarena.repositories.RoomMemberRepository;
import pt.isec.pd.quizarena.repositories.RoomRepository;
import pt.isec.pd.quizarena.repositories.SubjectRepository;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class RoomService {

    private final RoomRepository roomRepository;
    private final RoomMemberRepository roomMemberRepository;
    private final SubjectRepository subjectRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final EventBroadcaster events;
    private final SecureRandom random = new SecureRandom();

    @Autowired
    public RoomService(RoomRepository roomRepository,
                       RoomMemberRepository roomMemberRepository,
                       SubjectRepository subjectRepository,
                       EnrollmentRepository enrollmentRepository,
                       PasswordEncoder passwordEncoder,
                       EventBroadcaster events) {
        this.roomRepository = roomRepository;
        this.roomMemberRepository = roomMemberRepository;
        this.subjectRepository = subjectRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.events = events;
    }

    @Transactional
    public RoomResponse createRoom(User user, CreateRoomRequest req) {
        String visibility = req.visibility().trim().toUpperCase();
        if (!visibility.equals("PUBLIC") && !visibility.equals("PRIVATE")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "Visibility must be PUBLIC or PRIVATE.");
        }

        if (visibility.equals("PRIVATE") && (req.password() == null || req.password().isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "Password is required for PRIVATE rooms.");
        }

        Subject subject = subjectRepository.findById(req.subjectId()).orElse(null);
        if (subject == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "SUBJECT_NOT_FOUND", "Subject not found.");
        }

        if (!enrollmentRepository.existsByUserIdAndSubjectId(user.getId(), subject.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_ENROLLED",
                    "You must be enrolled in this subject to create a room.");
        }

        long openHosted = roomMemberRepository.countByUserIdAndRoleAndActiveTrueAndRoomStatus(
                user.getId(), "HOST", "OPEN");
        if (openHosted >= 10) {
            throw new ApiException(HttpStatus.CONFLICT, "ROOM_LIMIT_REACHED",
                    "Maximum limit of 10 open rooms reached.");
        }

        Instant now = Instant.now();
        Room room = new Room();
        room.setCode(generateUniqueCode());
        room.setName(req.name().trim());
        room.setSubject(subject);
        room.setVisibility(visibility);
        if (visibility.equals("PRIVATE")) {
            room.setPasswordHash(passwordEncoder.encode(req.password()));
        }
        room.setStatus("OPEN");
        room.setCreatedAt(now);
        room.setExpiresAt(now.plus(7, ChronoUnit.DAYS));

        room = roomRepository.save(room);

        RoomMember hostMember = new RoomMember();
        hostMember.setRoom(room);
        hostMember.setUser(user);
        hostMember.setRole("HOST");
        hostMember.setJoinedAt(now);
        hostMember.setActive(true);
        roomMemberRepository.save(hostMember);

        events.broadcast("ROOM_CREATED", user.getEmail(), "SUCCESS",
                "Room " + room.getCode() + " '" + room.getName() + "' (" + visibility + ")");
        return toDto(room);
    }

    @Transactional
    public PaginatedRooms listPublicRooms(User user, String subjectId, int page, int pageSize) {
        List<String> enrolledIds = new ArrayList<>();
        for (Enrollment e : enrollmentRepository.findByUserId(user.getId())) {
            enrolledIds.add(e.getSubject().getId());
        }

        if (enrolledIds.isEmpty()) {
            return new PaginatedRooms(List.of(), 0, 0);
        }

        List<String> filterIds = enrolledIds;
        if (subjectId != null && !subjectId.isBlank()) {
            if (!enrolledIds.contains(subjectId)) {
                return new PaginatedRooms(List.of(), 0, 0);
            }
            filterIds = List.of(subjectId);
        }

        // Rooms past their expiration date are closed here and left out of the list
        List<Room> openRooms = new ArrayList<>();
        for (Room room : roomRepository.findByStatusAndVisibilityAndSubjectIdIn("OPEN", "PUBLIC", filterIds)) {
            if (checkAndUpdateExpiration(room)) {
                openRooms.add(room);
            }
        }

        int totalCount = openRooms.size();
        int safePageSize = Math.max(1, Math.min(pageSize, 100));
        int totalPages = totalCount == 0 ? 0 : (int) Math.ceil((double) totalCount / safePageSize);
        int fromIndex = Math.min(Math.max(0, page) * safePageSize, totalCount);
        int toIndex = Math.min(fromIndex + safePageSize, totalCount);

        List<RoomResponse> items = new ArrayList<>();
        for (Room room : openRooms.subList(fromIndex, toIndex)) {
            items.add(toDto(room));
        }

        return new PaginatedRooms(items, totalCount, totalPages);
    }

    @Transactional
    public RoomResponse joinRoom(User user, JoinRoomRequest req) {
        String normalizedCode = req.code().trim().toUpperCase();
        Room room = roomRepository.findByCode(normalizedCode).orElse(null);
        if (room == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "ROOM_NOT_FOUND",
                    "Room not found with code: " + normalizedCode);
        }

        if (!checkAndUpdateExpiration(room)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "ROOM_NOT_FOUND", "Room is closed.");
        }

        RoomMember existing = roomMemberRepository.findByRoomIdAndUserId(room.getId(), user.getId()).orElse(null);
        if (existing != null) {
            if (existing.isKicked()) {
                throw new ApiException(HttpStatus.FORBIDDEN, "KICKED_FROM_ROOM",
                        "You were kicked from this room and cannot rejoin.");
            }
            if (existing.isActive()) {
                return toDto(room);
            }
        }

        if ("PRIVATE".equals(room.getVisibility())) {
            if (req.password() == null || !passwordEncoder.matches(req.password(), room.getPasswordHash())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "WRONG_PASSWORD",
                        "Invalid room password.");
            }
        }

        // Reuse the old membership if the user had left the room before
        RoomMember member = existing;
        if (member == null) {
            member = new RoomMember();
        }
        member.setRoom(room);
        member.setUser(user);
        member.setRole("MEMBER");
        member.setJoinedAt(Instant.now());
        member.setActive(true);
        roomMemberRepository.save(member);

        return toDto(room);
    }

    @Transactional
    public RoomResponse getRoom(User user, String roomId) {
        Room room = findOpenRoomOrThrow(roomId);
        verifyActiveMember(room.getId(), user.getId());
        return toDto(room);
    }

    @Transactional
    public List<RoomMemberResponse> getMembers(User user, String roomId) {
        Room room = findOpenRoomOrThrow(roomId);
        verifyActiveMember(room.getId(), user.getId());

        List<RoomMemberResponse> result = new ArrayList<>();
        for (RoomMember m : roomMemberRepository.findByRoomIdAndActiveTrueOrderByJoinedAtAsc(room.getId())) {
            result.add(new RoomMemberResponse(
                    m.getUser().getId(),
                    m.getUser().getName(),
                    m.getRole(),
                    m.getJoinedAt().toString()
            ));
        }
        return result;
    }

    public Room findOpenRoomOrThrow(String roomId) {
        Room room = roomRepository.findById(roomId).orElse(null);
        if (room == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "ROOM_NOT_FOUND", "Room not found.");
        }
        if (!checkAndUpdateExpiration(room)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "ROOM_NOT_FOUND", "Room is closed.");
        }
        return room;
    }

    public RoomMember verifyActiveMember(String roomId, String userId) {
        RoomMember member = roomMemberRepository.findByRoomIdAndUserId(roomId, userId).orElse(null);
        if (member == null || !member.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_ROOM_MEMBER",
                    "You are not an active member of this room.");
        }
        return member;
    }

    // Not a member or not the host: both answer 403 HOST_ROLE_REQUIRED, as in the contract
    public void verifyHost(String roomId, String userId) {
        RoomMember member = roomMemberRepository.findByRoomIdAndUserId(roomId, userId).orElse(null);
        if (member == null || !member.isActive() || !"HOST".equals(member.getRole())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "HOST_ROLE_REQUIRED",
                    "Only the room host can perform this action.");
        }
    }

    private boolean checkAndUpdateExpiration(Room room) {
        if ("CLOSED".equals(room.getStatus())) {
            return false;
        }
        if (room.getExpiresAt().isBefore(Instant.now())) {
            room.setStatus("CLOSED");
            room.setGeneratingQuiz(false);
            roomRepository.save(room);
            return false;
        }
        return true;
    }

    private String generateUniqueCode() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        String code;
        do {
            StringBuilder sb = new StringBuilder("QZ-");
            for (int i = 0; i < 4; i++) {
                sb.append(chars.charAt(random.nextInt(chars.length())));
            }
            code = sb.toString();
        } while (roomRepository.existsByCode(code));
        return code;
    }

    public RoomResponse toDto(Room room) {
        List<RoomMember> activeMembers = roomMemberRepository.findByRoomIdAndActiveTrueOrderByJoinedAtAsc(room.getId());
        String hostId = null;
        for (RoomMember m : activeMembers) {
            if ("HOST".equals(m.getRole())) {
                hostId = m.getUser().getId();
                break;
            }
        }

        Subject s = room.getSubject();
        SubjectResponse subjectDto = new SubjectResponse(s.getId(), s.getName(), s.getCourse(), s.getYear());

        return new RoomResponse(
                room.getId(),
                room.getCode(),
                room.getName(),
                subjectDto,
                room.getVisibility(),
                room.getStatus(),
                hostId,
                activeMembers.size(),
                room.getOpenQuizId(),
                room.getCreatedAt().toString(),
                room.getExpiresAt().toString(),
                room.isPublishDecisionPending(),
                room.isGeneratingQuiz()
        );
    }
}
