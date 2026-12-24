package pt.isec.pd.quizarena.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pt.isec.pd.quizarena.dto.ApiError;
import pt.isec.pd.quizarena.dto.AttemptProgressResponse;
import pt.isec.pd.quizarena.dto.NextQuestionResponse;
import pt.isec.pd.quizarena.dto.SubmitAnswerRequest;
import pt.isec.pd.quizarena.entities.Attempt;
import pt.isec.pd.quizarena.entities.User;
import pt.isec.pd.quizarena.security.AuthenticatedUserService;
import pt.isec.pd.quizarena.services.AttemptService;

@Tag(name = "Quiz Attempts")
@RestController
@RequestMapping("/api/v1")
public class AttemptController {

    private final AttemptService attemptService;
    private final AuthenticatedUserService authUserService;

    @Autowired
    public AttemptController(AttemptService attemptService, AuthenticatedUserService authUserService) {
        this.attemptService = attemptService;
        this.authUserService = authUserService;
    }

    @Operation(summary = "Start my attempt at a quiz")
    @PostMapping("/rooms/{roomId}/quizzes/{quizId}/attempts/me")
    public ResponseEntity<AttemptProgressResponse> startAttempt(Authentication auth,
                                                                @PathVariable("roomId") String roomId,
                                                                @PathVariable("quizId") String quizId) {
        User user = authUserService.getCurrentUser(auth);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(attemptService.startAttempt(user, roomId, quizId));
    }

    @Operation(summary = "Get the next question of my attempt (204 when finished)")
    @GetMapping("/rooms/{roomId}/quizzes/{quizId}/attempts/me/next-question")
    public ResponseEntity<NextQuestionResponse> getNextQuestion(Authentication auth,
                                                                @PathVariable("roomId") String roomId,
                                                                @PathVariable("quizId") String quizId) {
        User user = authUserService.getCurrentUser(auth);
        NextQuestionResponse next = attemptService.getNextQuestion(user, roomId, quizId);
        if (next == null) {
            return ResponseEntity.noContent().build(); // 204: no more questions
        }
        return ResponseEntity.ok(next);
    }

    @Operation(summary = "Answer the current question (server-side timer)")
    @PostMapping("/rooms/{roomId}/quizzes/{quizId}/attempts/me/answers")
    public ResponseEntity<AttemptProgressResponse> submitAnswer(Authentication auth,
                                                                @PathVariable("roomId") String roomId,
                                                                @PathVariable("quizId") String quizId,
                                                                @Valid @RequestBody SubmitAnswerRequest req) {
        User user = authUserService.getCurrentUser(auth);
        return ResponseEntity.ok(attemptService.submitAnswer(user, roomId, quizId, req));
    }

    // In progress: only the progress. Finished: full review with correct answers.
    // The two cases have different JSON, so the return type is ResponseEntity<?>
    @Operation(summary = "Get my attempt: progress, or full review when finished")
    @GetMapping("/rooms/{roomId}/quizzes/{quizId}/attempts/me")
    public ResponseEntity<?> getMyAttempt(Authentication auth,
                                          @PathVariable("roomId") String roomId,
                                          @PathVariable("quizId") String quizId) {
        User user = authUserService.getCurrentUser(auth);
        Attempt attempt = attemptService.findMyAttempt(user, roomId, quizId);

        if ("FINISHED".equals(attempt.getStatus())) {
            return ResponseEntity.ok(attemptService.buildReview(attempt));
        }
        return ResponseEntity.ok(attemptService.toProgress(attempt));
    }

    @Operation(summary = "Get the review of one of my past attempts", description = "Not implemented yet (returns 501).")
    @GetMapping("/me/attempts/{attemptId}")
    public ResponseEntity<ApiError> getAttemptById(@PathVariable("attemptId") String attemptId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }
}
