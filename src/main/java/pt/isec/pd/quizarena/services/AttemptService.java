package pt.isec.pd.quizarena.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.isec.pd.quizarena.dto.AnswerReviewItem;
import pt.isec.pd.quizarena.dto.AttemptProgressResponse;
import pt.isec.pd.quizarena.dto.AttemptReviewResponse;
import pt.isec.pd.quizarena.dto.NextQuestionResponse;
import pt.isec.pd.quizarena.dto.QuestionSource;
import pt.isec.pd.quizarena.dto.SubmitAnswerRequest;
import pt.isec.pd.quizarena.entities.Answer;
import pt.isec.pd.quizarena.entities.Attempt;
import pt.isec.pd.quizarena.entities.Document;
import pt.isec.pd.quizarena.entities.Question;
import pt.isec.pd.quizarena.entities.Quiz;
import pt.isec.pd.quizarena.entities.Room;
import pt.isec.pd.quizarena.entities.User;
import pt.isec.pd.quizarena.events.EventBroadcaster;
import pt.isec.pd.quizarena.exceptions.ApiException;
import pt.isec.pd.quizarena.repositories.AnswerRepository;
import pt.isec.pd.quizarena.repositories.AttemptRepository;
import pt.isec.pd.quizarena.repositories.DocumentRepository;
import pt.isec.pd.quizarena.repositories.QuestionRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// A member answering a quiz: start the attempt, get questions one by one,
// send answers (with the server-side timer) and see the final review.
// noRollbackFor: an ApiException (e.g. 409 QUIZ_EXPIRED) is a normal answer to the client,
// so changes made before it (quiz marked EXPIRED, attempts finished) must be kept.
@Service
public class AttemptService {

    private final AttemptRepository attemptRepository;
    private final AnswerRepository answerRepository;
    private final QuestionRepository questionRepository;
    private final DocumentRepository documentRepository;
    private final RoomService roomService;
    private final QuizService quizService;
    private final EventBroadcaster events;

    @Autowired
    public AttemptService(AttemptRepository attemptRepository,
                          AnswerRepository answerRepository,
                          QuestionRepository questionRepository,
                          DocumentRepository documentRepository,
                          RoomService roomService,
                          QuizService quizService,
                          EventBroadcaster events) {
        this.attemptRepository = attemptRepository;
        this.answerRepository = answerRepository;
        this.questionRepository = questionRepository;
        this.documentRepository = documentRepository;
        this.roomService = roomService;
        this.quizService = quizService;
        this.events = events;
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AttemptProgressResponse startAttempt(User user, String roomId, String quizId) {
        Quiz quiz = findOpenQuizForMember(user, roomId, quizId);

        if (attemptRepository.findByQuizIdAndUserId(quiz.getId(), user.getId()).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "ATTEMPT_ALREADY_EXISTS",
                    "You have already started an attempt for this quiz.");
        }

        Attempt attempt = new Attempt();
        attempt.setQuiz(quiz);
        attempt.setUser(user);
        attempt.setStatus("IN_PROGRESS");
        attempt.setAnswered(0);
        attempt.setTotal(quiz.getQuestionCount());
        attempt.setStartedAt(Instant.now());
        attempt = attemptRepository.save(attempt);

        return toProgress(attempt);
    }

    // Returns null when the attempt has no more questions (controller answers 204)
    @Transactional(noRollbackFor = ApiException.class)
    public NextQuestionResponse getNextQuestion(User user, String roomId, String quizId) {
        Quiz quiz = findOpenQuizForMember(user, roomId, quizId);
        Attempt attempt = findAttemptOrThrow(quiz.getId(), user.getId());
        skipQuestionIfTimeIsOver(attempt, quiz);

        if ("FINISHED".equals(attempt.getStatus())) {
            return null;
        }

        int nextPos = attempt.getAnswered() + 1;
        Question question = questionRepository.findByQuizIdAndPosition(quiz.getId(), nextPos).orElse(null);
        if (question == null) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                    "Question position missing.");
        }

        // The timer starts the first time the question is sent to the user
        if (attempt.getCurrentQuestionServedAt() == null) {
            attempt.setCurrentQuestionServedAt(Instant.now());
            attemptRepository.save(attempt);
        }

        Instant deadline = attempt.getCurrentQuestionServedAt().plusSeconds(quiz.getSecondsPerQuestion());
        String fileName = "document";
        Document sourceDoc = documentRepository.findById(question.getSourceDocumentId()).orElse(null);
        if (sourceDoc != null) {
            fileName = sourceDoc.getFileName();
        }

        QuestionSource source = new QuestionSource(
                question.getSourceDocumentId(),
                fileName,
                question.getSourceRef(),
                question.getSourceExcerpt()
        );

        return new NextQuestionResponse(
                question.getId(),
                question.getPosition(),
                attempt.getTotal(),
                question.getText(),
                question.getOptions(),
                question.getHint(),
                source,
                deadline.toString()
        );
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AttemptProgressResponse submitAnswer(User user, String roomId, String quizId, SubmitAnswerRequest req) {
        Quiz quiz = findOpenQuizForMember(user, roomId, quizId);
        Attempt attempt = findAttemptOrThrow(quiz.getId(), user.getId());

        if ("FINISHED".equals(attempt.getStatus()) || attempt.getAnswered() >= attempt.getTotal()) {
            throw new ApiException(HttpStatus.CONFLICT, "ATTEMPT_ALREADY_EXISTS",
                    "Attempt is already finished.");
        }

        int expectedPos = attempt.getAnswered() + 1;
        Question currentQuestion = questionRepository.findByQuizIdAndPosition(quiz.getId(), expectedPos).orElse(null);
        if (currentQuestion == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "QUESTION_NOT_FOUND", "Current question not found.");
        }

        if (!currentQuestion.getId().equals(req.questionId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "Submitted questionId does not match the current question.");
        }

        Instant now = Instant.now();
        Instant servedAt = attempt.getCurrentQuestionServedAt() != null ? attempt.getCurrentQuestionServedAt() : now;
        long elapsedMs = Math.max(0L, Duration.between(servedAt, now).toMillis());

        // Too late: nothing is saved here; the next call to next-question
        // counts this question as incorrect and serves the following one
        if (elapsedMs > timeLimitMs(quiz)) {
            throw new ApiException(HttpStatus.CONFLICT, "QUESTION_TIME_EXPIRED",
                    "Time limit for this question has expired.");
        }

        Answer answer = new Answer();
        answer.setAttempt(attempt);
        answer.setQuestion(currentQuestion);
        answer.setChosenOption(req.chosenOption());
        answer.setCorrect(req.chosenOption() == currentQuestion.getCorrectOption());
        answer.setTimeMs(elapsedMs);
        answerRepository.save(answer);

        attempt.setAnswered(expectedPos);
        attempt.setCurrentQuestionServedAt(null);

        if (attempt.getAnswered() >= attempt.getTotal()) {
            finishAttempt(attempt, quiz);
        }
        attemptRepository.save(attempt);

        return toProgress(attempt);
    }

    // Used by GET .../attempts/me: the controller decides between progress and review
    @Transactional
    public Attempt findMyAttempt(User user, String roomId, String quizId) {
        Room room = roomService.findOpenRoomOrThrow(roomId);
        roomService.verifyActiveMember(room.getId(), user.getId());

        Quiz quiz = quizService.findQuizInRoom(room.getId(), quizId);
        quizService.checkAndUpdateQuizExpiration(quiz); // finishes the attempt if the quiz expired

        Attempt attempt = findAttemptOrThrow(quiz.getId(), user.getId());
        skipQuestionIfTimeIsOver(attempt, quiz);
        return attempt;
    }

    // Full review (correct answers and explanations), only for finished attempts
    @Transactional
    public AttemptReviewResponse buildReview(Attempt attempt) {
        List<Question> questions = questionRepository.findByQuizIdOrderByPositionAsc(attempt.getQuiz().getId());
        Map<String, Answer> answersByQ = new HashMap<>();
        for (Answer a : answerRepository.findByAttemptId(attempt.getId())) {
            answersByQ.put(a.getQuestion().getId(), a);
        }

        List<AnswerReviewItem> review = new ArrayList<>();
        for (Question q : questions) {
            Answer a = answersByQ.get(q.getId());
            review.add(new AnswerReviewItem(
                    q.getId(),
                    q.getPosition(),
                    q.getText(),
                    q.getOptions(),
                    a != null ? a.getChosenOption() : null,
                    q.getCorrectOption(),
                    a != null && a.isCorrect(),
                    a != null ? a.getTimeMs() : 0L,
                    q.getExplanation(),
                    q.getHint(),
                    q.getSourceExcerpt(),
                    q.getSourceDocumentId(),
                    q.getSourceRef()
            ));
        }

        return new AttemptReviewResponse(
                attempt.getId(),
                attempt.getQuiz().getId(),
                attempt.getStatus(),
                attempt.getAnswered(),
                attempt.getTotal(),
                attempt.getCorrectCount() != null ? attempt.getCorrectCount() : 0,
                attempt.getScore() != null ? attempt.getScore() : 0.0,
                attempt.getTotalTimeMs() != null ? attempt.getTotalTimeMs() : 0L,
                attempt.getAverageResponseTimeMs() != null ? attempt.getAverageResponseTimeMs() : 0.0,
                review
        );
    }

    public AttemptProgressResponse toProgress(Attempt attempt) {
        return new AttemptProgressResponse(
                attempt.getId(),
                attempt.getQuiz().getId(),
                attempt.getStatus(),
                attempt.getAnswered(),
                attempt.getTotal()
        );
    }

    // Common checks: open room, active member, quiz of this room and not expired
    private Quiz findOpenQuizForMember(User user, String roomId, String quizId) {
        Room room = roomService.findOpenRoomOrThrow(roomId);
        roomService.verifyActiveMember(room.getId(), user.getId());

        Quiz quiz = quizService.findQuizInRoom(room.getId(), quizId);
        if (!quizService.checkAndUpdateQuizExpiration(quiz)) {
            throw new ApiException(HttpStatus.CONFLICT, "QUIZ_EXPIRED", "This quiz has already expired.");
        }
        return quiz;
    }

    private Attempt findAttemptOrThrow(String quizId, String userId) {
        Attempt attempt = attemptRepository.findByQuizIdAndUserId(quizId, userId).orElse(null);
        if (attempt == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "ATTEMPT_NOT_FOUND", "Attempt not found.");
        }
        return attempt;
    }

    // Time to answer one question: secondsPerQuestion plus 2 s of network tolerance
    private long timeLimitMs(Quiz quiz) {
        return (quiz.getSecondsPerQuestion() + 2L) * 1000L;
    }

    // If the served question was not answered in time, it counts as incorrect
    // (no Answer is saved for it) and the attempt moves on to the next question
    private void skipQuestionIfTimeIsOver(Attempt attempt, Quiz quiz) {
        Instant servedAt = attempt.getCurrentQuestionServedAt();
        if (!"IN_PROGRESS".equals(attempt.getStatus()) || servedAt == null) {
            return;
        }
        if (Instant.now().isBefore(servedAt.plusMillis(timeLimitMs(quiz)))) {
            return; // still in time
        }

        attempt.setAnswered(attempt.getAnswered() + 1);
        attempt.setCurrentQuestionServedAt(null);
        if (attempt.getAnswered() >= attempt.getTotal()) {
            finishAttempt(attempt, quiz);
        }
        attemptRepository.save(attempt);
    }

    // Last question answered (or its time ran out): calculate the result and notify the observers
    private void finishAttempt(Attempt attempt, Quiz quiz) {
        attempt.finish(answerRepository.findByAttemptId(attempt.getId()));
        events.broadcast("ATTEMPT_FINISHED", attempt.getUser().getEmail(), "SUCCESS",
                "Quiz '" + quiz.getTitle() + "': " + attempt.getCorrectCount() + "/" + attempt.getTotal()
                        + " correct, score " + attempt.getScore());
    }
}
