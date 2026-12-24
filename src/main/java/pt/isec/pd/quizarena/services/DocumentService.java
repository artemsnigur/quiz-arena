package pt.isec.pd.quizarena.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import pt.isec.pd.quizarena.dto.DocumentResponse;
import pt.isec.pd.quizarena.dto.DocumentTextResponse;
import pt.isec.pd.quizarena.dto.UploaderSummary;
import pt.isec.pd.quizarena.entities.Document;
import pt.isec.pd.quizarena.entities.Room;
import pt.isec.pd.quizarena.entities.RoomMember;
import pt.isec.pd.quizarena.entities.Subject;
import pt.isec.pd.quizarena.entities.User;
import pt.isec.pd.quizarena.exceptions.ApiException;
import pt.isec.pd.quizarena.repositories.DocumentRepository;
import pt.isec.pd.quizarena.repositories.EnrollmentRepository;
import pt.isec.pd.quizarena.repositories.RoomMemberRepository;
import pt.isec.pd.quizarena.repositories.SubjectRepository;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class DocumentService {

    private static final long MAX_BYTES = 10L * 1024 * 1024; // 10 MiB

    private final DocumentRepository documentRepository;
    private final SubjectRepository subjectRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final RoomMemberRepository roomMemberRepository;
    private final RoomService roomService;
    private final TextExtractionService textExtractionService;

    @Autowired
    public DocumentService(DocumentRepository documentRepository,
                           SubjectRepository subjectRepository,
                           EnrollmentRepository enrollmentRepository,
                           RoomMemberRepository roomMemberRepository,
                           RoomService roomService,
                           TextExtractionService textExtractionService) {
        this.documentRepository = documentRepository;
        this.subjectRepository = subjectRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.roomMemberRepository = roomMemberRepository;
        this.roomService = roomService;
        this.textExtractionService = textExtractionService;
    }

    public DocumentResponse uploadPublic(User user, MultipartFile file, String subjectId) {
        if (subjectId == null || subjectId.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "subjectId is required.");
        }

        Subject subject = subjectRepository.findById(subjectId).orElse(null);
        if (subject == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "SUBJECT_NOT_FOUND", "Subject not found.");
        }

        if (!enrollmentRepository.existsByUserIdAndSubjectId(user.getId(), subject.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_ENROLLED",
                    "You must be enrolled in this subject to upload public documents.");
        }

        return storeAndExtract(user, file, subject, null, "PUBLIC");
    }

    public DocumentResponse uploadToRoom(User user, String roomId, MultipartFile file) {
        Room room = roomService.findOpenRoomOrThrow(roomId);
        roomService.verifyHost(room.getId(), user.getId());

        return storeAndExtract(user, file, room.getSubject(), room, "ROOM");
    }

    public List<DocumentResponse> listRoomDocuments(User user, String roomId) {
        Room room = roomService.findOpenRoomOrThrow(roomId);
        roomService.verifyActiveMember(room.getId(), user.getId());

        List<DocumentResponse> result = new ArrayList<>();
        for (Document doc : documentRepository.findByRoomIdAndDeletedFalse(room.getId())) {
            result.add(toDto(doc));
        }
        return result;
    }

    public DocumentTextResponse getExtractedText(User user, String documentId) {
        Document doc = documentRepository.findById(documentId).orElse(null);
        if (doc == null || doc.isDeleted()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "DOCUMENT_NOT_FOUND", "Document not found.");
        }

        verifyDocumentAccess(user, doc);

        if (!"READY".equals(doc.getTextStatus()) || doc.getExtractedText() == null) {
            throw new ApiException(HttpStatus.CONFLICT, "TEXT_NOT_READY",
                    "Document text extraction is still processing or failed.");
        }

        return new DocumentTextResponse(doc.getId(), doc.getExtractedText());
    }

    private void verifyDocumentAccess(User user, Document doc) {
        if ("ADMIN".equals(user.getRole())) {
            return;
        }
        if ("PUBLIC".equals(doc.getScope())) {
            if (!enrollmentRepository.existsByUserIdAndSubjectId(user.getId(), doc.getSubject().getId())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "DOCUMENT_NOT_ACCESSIBLE",
                        "You are not enrolled in this document's subject.");
            }
        } else if (doc.getRoom() != null) {
            RoomMember member = roomMemberRepository.findByRoomIdAndUserId(doc.getRoom().getId(), user.getId()).orElse(null);
            if (member == null || !member.isActive()) {
                throw new ApiException(HttpStatus.FORBIDDEN, "DOCUMENT_NOT_ACCESSIBLE",
                        "You are not a member of the room owning this document.");
            }
        }
    }

    private DocumentResponse storeAndExtract(User user, MultipartFile file, Subject subject, Room room, String scope) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "File is required.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ApiException(HttpStatus.CONTENT_TOO_LARGE, "FILE_TOO_LARGE",
                    "File exceeds the 10 MiB limit.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Unable to read uploaded file.");
        }

        String rawName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document.txt";
        String safeFileName = Paths.get(rawName).getFileName().toString();
        String lowerName = safeFileName.toLowerCase();

        boolean isPdf = lowerName.endsWith(".pdf") && hasPdfMagicBytes(bytes);
        boolean isTxt = lowerName.endsWith(".txt") && isValidUtf8(bytes);

        if (!isPdf && !isTxt) {
            throw new ApiException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_FILE_TYPE",
                    "Only valid PDF or UTF-8 TXT files are allowed.");
        }

        Path uploadDir = Paths.get("uploads");
        String storedFileName = UUID.randomUUID() + "_" + safeFileName;
        Path targetPath = uploadDir.resolve(storedFileName);

        try {
            Files.createDirectories(uploadDir);
            Files.write(targetPath, bytes);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                    "Failed to store file on server.");
        }

        Document doc = new Document();
        doc.setFileName(safeFileName);
        doc.setStoragePath(targetPath.toString());
        doc.setSizeBytes(bytes.length);
        doc.setUploadedBy(user);
        doc.setSubject(subject);
        doc.setRoom(room);
        doc.setScope(scope);
        doc.setCreatedAt(Instant.now());

        doc.setTextStatus("PROCESSING");

        // save() commits right away (no @Transactional on the upload methods),
        // so the background thread can already find the document in the database
        doc = documentRepository.save(doc);
        textExtractionService.extractLater(doc.getId());

        return toDto(doc);
    }

    private boolean hasPdfMagicBytes(byte[] bytes) {
        return bytes.length >= 5
                && bytes[0] == '%'
                && bytes[1] == 'P'
                && bytes[2] == 'D'
                && bytes[3] == 'F'
                && bytes[4] == '-';
    }

    private boolean isValidUtf8(byte[] bytes) {
        CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder();
        try {
            decoder.decode(ByteBuffer.wrap(bytes));
            return true;
        } catch (CharacterCodingException e) {
            return false;
        }
    }

    public DocumentResponse toDto(Document doc) {
        return new DocumentResponse(
                doc.getId(),
                doc.getFileName(),
                doc.getSizeBytes(),
                doc.getPageCount(),
                new UploaderSummary(doc.getUploadedBy().getId(), doc.getUploadedBy().getName()),
                doc.getSubject().getId(),
                doc.getRoom() != null ? doc.getRoom().getId() : null,
                doc.getScope(),
                doc.getTextStatus(),
                doc.getCreatedAt().toString()
        );
    }
}