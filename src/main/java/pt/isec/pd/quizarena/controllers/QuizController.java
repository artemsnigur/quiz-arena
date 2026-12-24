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
import pt.isec.pd.quizarena.dto.CreateQuizRequest;
import pt.isec.pd.quizarena.dto.QuizResponse;
import pt.isec.pd.quizarena.entities.User;
import pt.isec.pd.quizarena.security.AuthenticatedUserService;
import pt.isec.pd.quizarena.services.QuizService;

import java.util.List;

@Tag(name = "Quizzes")
@RestController
@RequestMapping("/api/v1")
public class QuizController {

    private final QuizService quizService;
    private final AuthenticatedUserService authUserService;

    @Autowired
    public QuizController(QuizService quizService, AuthenticatedUserService authUserService) {
        this.quizService = quizService;
        this.authUserService = authUserService;
    }

    @Operation(summary = "Notify that a quiz is being generated", description = "Not implemented yet (returns 501).")
    @PostMapping("/rooms/{roomId}/quizzes/generating")
    public ResponseEntity<ApiError> notifyGenerating(@PathVariable("roomId") String roomId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "Cancel the quiz generation", description = "Not implemented yet (returns 501).")
    @DeleteMapping("/rooms/{roomId}/quizzes/generating")
    public ResponseEntity<ApiError> cancelGenerating(@PathVariable("roomId") String roomId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "Create a quiz with its questions (HOST only)")
    @PostMapping("/rooms/{roomId}/quizzes")
    public ResponseEntity<QuizResponse> createQuiz(Authentication auth,
                                                   @PathVariable("roomId") String roomId,
                                                   @Valid @RequestBody CreateQuizRequest req) {
        User user = authUserService.getCurrentUser(auth);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(quizService.createQuiz(user, roomId, req));
    }

    @Operation(summary = "List the quizzes of a room (filter by status)")
    @GetMapping("/rooms/{roomId}/quizzes")
    public ResponseEntity<List<QuizResponse>> listQuizzes(
            Authentication auth,
            @PathVariable("roomId") String roomId,
            @RequestParam(value = "status", required = false) String status) {
        User user = authUserService.getCurrentUser(auth);
        return ResponseEntity.ok(quizService.listQuizzes(user, roomId, status));
    }

    @Operation(summary = "Get the details of a quiz")
    @GetMapping("/rooms/{roomId}/quizzes/{quizId}")
    public ResponseEntity<QuizResponse> getQuiz(Authentication auth,
                                                @PathVariable("roomId") String roomId,
                                                @PathVariable("quizId") String quizId) {
        User user = authUserService.getCurrentUser(auth);
        return ResponseEntity.ok(quizService.getQuiz(user, roomId, quizId));
    }

    @Operation(summary = "Close a quiz before it expires (HOST only)", description = "Not implemented yet (returns 501).")
    @PostMapping("/rooms/{roomId}/quizzes/{quizId}/close")
    public ResponseEntity<ApiError> closeQuiz(@PathVariable("roomId") String roomId,
                                          @PathVariable("quizId") String quizId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "Get the results of all members for a quiz", description = "Not implemented yet (returns 501).")
    @GetMapping("/rooms/{roomId}/quizzes/{quizId}/results")
    public ResponseEntity<ApiError> getQuizResults(@PathVariable("roomId") String roomId,
                                               @PathVariable("quizId") String quizId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "Report an error in an AI-generated question", description = "Not implemented yet (returns 501).")
    @PostMapping("/questions/{questionId}/error-reports")
    public ResponseEntity<ApiError> reportAiError(@PathVariable("questionId") String questionId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }
}