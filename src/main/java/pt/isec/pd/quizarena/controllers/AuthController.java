package pt.isec.pd.quizarena.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import pt.isec.pd.quizarena.dto.AuthResponse;
import pt.isec.pd.quizarena.dto.LoginRequest;
import pt.isec.pd.quizarena.dto.RegisterRequest;
import pt.isec.pd.quizarena.security.TokenBlacklistService;
import pt.isec.pd.quizarena.services.AuthService;

@Tag(name = "Authentication")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final TokenBlacklistService tokenBlacklistService;

    @Autowired
    public AuthController(AuthService authService,
                          TokenBlacklistService tokenBlacklistService) {
        this.authService = authService;
        this.tokenBlacklistService = tokenBlacklistService;
    }

    @Operation(summary = "Register a student account and return a JWT")
    @SecurityRequirements() // public endpoint: no token needed
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(req));
    }

    // Login with HTTP Basic (Authorization header) or, as an alternative, with a JSON body
    @Operation(summary = "Log in with HTTP Basic and return a JWT")
    @SecurityRequirement(name = "basicAuth")
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(Authentication basicAuth,
                                              @RequestBody(required = false) LoginRequest req) {
        String email;

        if (basicAuth != null && basicAuth.isAuthenticated()) {
            email = basicAuth.getName().toLowerCase().trim();
        } else if (req != null && req.email() != null && req.password() != null) {
            email = req.email().toLowerCase().trim();
            authService.checkPassword(email, req.password());
        } else {
            authService.rejectMissingCredentials();
            return null; // not reached: the method above always throws
        }

        return ResponseEntity.ok(authService.login(email));
    }

    // The current JWT goes to the blacklist, so it can no longer be used
    @Operation(summary = "Log out and revoke the current JWT")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(Authentication auth) {
        if (auth instanceof JwtAuthenticationToken jwtAuth) {
            Jwt jwt = jwtAuth.getToken();
            tokenBlacklistService.revoke(jwt.getTokenValue(), jwt.getExpiresAt());
        }
        return ResponseEntity.noContent().build();
    }
}
