package pt.isec.pd.quizarena.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pt.isec.pd.quizarena.dto.ApiError;
import pt.isec.pd.quizarena.dto.UserResponse;
import pt.isec.pd.quizarena.entities.User;
import pt.isec.pd.quizarena.security.AuthenticatedUserService;
import pt.isec.pd.quizarena.services.UserService;

@Tag(name = "User Profile")
@RestController
@RequestMapping("/api/v1/me")
public class UserController {

    private final AuthenticatedUserService authUserService;
    private final UserService userService;

    @Autowired
    public UserController(AuthenticatedUserService authUserService,
                          UserService userService) {
        this.authUserService = authUserService;
        this.userService = userService;
    }

    @Operation(summary = "Get the profile of the authenticated user")
    @GetMapping
    public ResponseEntity<UserResponse> getProfile(Authentication auth) {
        User user = authUserService.getCurrentUser(auth);
        return ResponseEntity.ok(userService.toUserResponse(user));
    }

    @Operation(summary = "Update the profile of the authenticated user", description = "Not implemented yet (returns 501).")
    @PutMapping
    public ResponseEntity<ApiError> updateProfile() {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "Get personal accuracy and time statistics", description = "Not implemented yet (returns 501).")
    @GetMapping("/stats")
    public ResponseEntity<ApiError> getStats() {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }

    @Operation(summary = "List quiz history and pending quizzes", description = "Not implemented yet (returns 501).")
    @GetMapping("/quizzes")
    public ResponseEntity<ApiError> getQuizHistory() {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(ApiError.notImplemented());
    }
}
