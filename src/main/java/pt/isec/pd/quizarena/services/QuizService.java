package pt.isec.pd.quizarena.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.isec.pd.quizarena.dto.CreateQuestionRequest;
import pt.isec.pd.quizarena.dto.CreateQuizRequest;
import pt.isec.pd.quizarena.dto.QuizProgress;
import pt.isec.pd.quizarena.dto.QuizResponse;
import pt.isec.pd.quizarena.entities.Attempt;
import pt.isec.pd.quizarena.entities.Document;
import pt.isec.pd.quizarena.entities.Question;
import pt.isec.pd.quizarena.entities.Quiz;
import pt.isec.pd.quizarena.entities.Room;
import pt.isec.pd.quizarena.entities.User;
import pt.isec.pd.quizarena.exceptions.ApiException;
import pt.isec.pd.quizarena.repositories.AnswerRepository;
import pt.isec.pd.quizarena.repositories.AttemptRepository;
import pt.isec.pd.quizarena.repositories.DocumentRepository;
import pt.isec.pd.quizarena.repositories.EnrollmentRepository;
import pt.isec.pd.quizarena.repositories.QuestionRepository;
import pt.isec.pd.quizarena.repositories.QuizRepository;
import pt.isec.pd.quizarena.repositories.RoomMemberRepository;
import pt.isec.pd.quizarena.repositories.RoomRepository;

import pt.isec.pd.quizarena.events.EventBroadcaster;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Quizzes of a room: created by the host, listed and read by the members
@Service
public class QuizService {

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final AttemptRepository attemptRepository;
    private final AnswerRepository answerRepository;
    private final DocumentRepository documentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final RoomRepository roomRepository;
    private final RoomMemberRepository roomMemberRepository;
    private final RoomService roomService;
    private final EventBroadcaster events;

    @Autowired
    public QuizService(QuizRepository quizRepository,
                       QuestionRepository questionRepository,
                       AttemptRepository attemptRepository,
                       AnswerRepository answerRepository,
                       DocumentRepository documentRepository,
                       EnrollmentRepository enrollmentRepository,
                       RoomRepository roomRepository,
                       RoomMemberRepository roomMemberRepository,
                       RoomService roomService,
                       EventBroadcaster events) {
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
        this.answerRepository = answerRepository;
        this.documentRepository = documentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.roomRepository = roomRepository;
        this.roomMemberRepository = roomMemberRepository;
        this.roomService = roomService;
        this.events = events;
    }

    @Transactional
    public QuizResponse createQuiz(User user, String roomId, CreateQuizRequest req) {
        Room room = roomService.findOpenRoomOrThrow(roomId);
        roomService.verifyHost(room.getId(), user.getId());

        Optional<Quiz> existingOpen = quizRepository.findByRoomIdAndStatus(room.getId(), "OPEN");
        if (existingOpen.isPresent() && checkAndUpdateQuizExpiration(existingOpen.get())) {
            throw new ApiException(HttpStatus.CONFLICT, "QUIZ_ALREADY_OPEN",
                    "There is already an open quiz in this room.");
        }

        String difficulty = req.difficulty().trim().toUpperCase();
        if (!difficulty.equals("EASY") && !difficulty.equals("MEDIUM") && !difficulty.equals("HARD")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "Difficulty must be EASY, MEDIUM, or HARD.");
        }

        Instant expiresAt;
        try {
            expiresAt = Instant.parse(req.expiresAt());
        } catch (DateTimeParseException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "expiresAt must be a valid ISO-8601 UTC timestamp.");
        }

        Instant now = Instant.now();
        if (!expiresAt.isAfter(now) || expiresAt.isAfter(room.getExpiresAt())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "expiresAt must be in the future and not after room expiration.");
        }

        List<String> seenIds = new ArrayList<>();
        List<Document> docs = new ArrayList<>();
        for (String docId : req.documentIds()) {
            if (seenIds.contains(docId)) {
                continue; // ignore repeated ids
            }
            seenIds.add(docId);

            Document doc = documentRepository.findById(docId).orElse(null);
            if (doc == null || doc.isDeleted()) {
                throw new ApiException(HttpStatus.FORBIDDEN, "DOCUMENT_NOT_ACCESSIBLE",
                        "Document not found or inaccessible: " + docId);
            }

            boolean belongsToRoom = doc.getRoom() != null && doc.getRoom().getId().equals(room.getId());
            boolean isAccessiblePublic = "PUBLIC".equals(doc.getScope())
                    && enrollmentRepository.existsByUserIdAndSubjectId(user.getId(), doc.getSubject().getId());

            if (!belongsToRoom && !isAccessiblePublic) {
                throw new ApiException(HttpStatus.FORBIDDEN, "DOCUMENT_NOT_ACCESSIBLE",
                        "Document does not belong to this room or your enrolled subjects.");
            }
            if (!"READY".equals(doc.getTextStatus())) {
                throw new ApiException(HttpStatus.CONFLICT, "TEXT_NOT_READY",
                        "Document text is not ready yet: " + docId);
            }
            docs.add(doc);
        }

        Quiz quiz = new Quiz();
        quiz.setRoom(room);
        quiz.setTitle(req.title().trim());
        quiz.setDocuments(docs);
        quiz.setDifficulty(difficulty);
        quiz.setDevilsAdvocateMode(Boolean.TRUE.equals(req.devilsAdvocateMode()));
        quiz.setSecondsPerQuestion(req.secondsPerQuestion());
        quiz.setExpiresAt(expiresAt);
        quiz.setStatus("OPEN");
        quiz.setQuestionCount(req.questions().size());
        quiz.setCreatedAt(now);
        quiz = quizRepository.save(quiz);

        List<Question> questionsToSave = new ArrayList<>();
        int pos = 1;
        for (CreateQuestionRequest qReq : req.questions()) {
            Question q = new Question();
            q.setQuiz(quiz);
            q.setPosition(pos++);
            q.setText(qReq.text().trim());
            q.setOptions(new ArrayList<>(qReq.options()));
            q.setCorrectOption(qReq.correctOption());
            q.setExplanation(qReq.explanation().trim());
            q.setHint(qReq.hint());
            q.setSourceExcerpt(qReq.sourceExcerpt());
            q.setSourceRef(qReq.sourceRef());
            q.setSourceDocumentId(qReq.sourceDocumentId());
            questionsToSave.add(q);
        }
        questionRepository.saveAll(questionsToSave);

        room.setOpenQuizId(quiz.getId());
        room.setGeneratingQuiz(false);
        roomRepository.save(room);

        events.broadcast("QUIZ_CREATED", user.getEmail(), "SUCCESS",
                "Quiz '" + quiz.getTitle() + "' with " + quiz.getQuestionCount() + " questions in room " + room.getCode());
        return toQuizDto(quiz);
    }

    @Transactional
    public List<QuizResponse> listQuizzes(User user, String roomId, String statusFilter) {
        Room room = roomService.findOpenRoomOrThrow(roomId);
        roomService.verifyActiveMember(room.getId(), user.getId());

        String upper = null;
        if (statusFilter != null && !statusFilter.isBlank()) {
            upper = statusFilter.trim().toUpperCase();
        }

        List<QuizResponse> result = new ArrayList<>();
        for (Quiz quiz : quizRepository.findByRoomIdOrderByCreatedAtDesc(room.getId())) {
            checkAndUpdateQuizExpiration(quiz); // marks old quizzes as EXPIRED
            if (upper == null || upper.equals(quiz.getStatus())) {
                result.add(toQuizDto(quiz));
            }
        }
        return result;
    }

    @Transactional
    public QuizResponse getQuiz(User user, String roomId, String quizId) {
        Room room = roomService.findOpenRoomOrThrow(roomId);
        roomService.verifyActiveMember(room.getId(), user.getId());

        Quiz quiz = findQuizInRoom(room.getId(), quizId);
        checkAndUpdateQuizExpiration(quiz);

        return toQuizDto(quiz);
    }

    // Also used by AttemptService
    public Quiz findQuizInRoom(String roomId, String quizId) {
        Quiz quiz = quizRepository.findById(quizId).orElse(null);
        if (quiz == null || !quiz.getRoom().getId().equals(roomId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "QUIZ_NOT_FOUND", "Quiz not found in this room.");
        }
        return quiz;
    }

    // Marks the quiz as EXPIRED when its time has passed; returns true if it is still open.
    // Attempts still IN_PROGRESS are finished: the questions not answered count as incorrect.
    public boolean checkAndUpdateQuizExpiration(Quiz quiz) {
        if ("EXPIRED".equals(quiz.getStatus())) {
            return false;
        }
        if (quiz.getExpiresAt().isBefore(Instant.now())) {
            quiz.setStatus("EXPIRED");
            quizRepository.save(quiz);

            for (Attempt attempt : attemptRepository.findByQuizIdAndStatus(quiz.getId(), "IN_PROGRESS")) {
                attempt.finish(answerRepository.findByAttemptId(attempt.getId()));
                attemptRepository.save(attempt);
            }

            Room room = quiz.getRoom();
            if (quiz.getId().equals(room.getOpenQuizId())) {
                room.setOpenQuizId(null);
                roomRepository.save(room);
            }
            return false;
        }
        return true;
    }

    private QuizResponse toQuizDto(Quiz quiz) {
        int finished = (int) attemptRepository.countByQuizIdAndStatus(quiz.getId(), "FINISHED");
        int members = (int) roomMemberRepository.countByRoomIdAndActiveTrue(quiz.getRoom().getId());
        List<String> docIds = new ArrayList<>();
        for (Document d : quiz.getDocuments()) {
            docIds.add(d.getId());
        }

        return new QuizResponse(
                quiz.getId(),
                quiz.getRoom().getId(),
                quiz.getTitle(),
                docIds,
                quiz.getDifficulty(),
                quiz.isDevilsAdvocateMode(),
                quiz.getSecondsPerQuestion(),
                quiz.getExpiresAt().toString(),
                quiz.getStatus(),
                quiz.getQuestionCount(),
                new QuizProgress(finished, members),
                quiz.getCreatedAt().toString()
        );
    }
}