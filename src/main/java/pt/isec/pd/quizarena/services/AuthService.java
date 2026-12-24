package pt.isec.pd.quizarena.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import pt.isec.pd.quizarena.dto.AuthResponse;
import pt.isec.pd.quizarena.dto.RegisterRequest;
import pt.isec.pd.quizarena.dto.TokenData;
import pt.isec.pd.quizarena.entities.User;
import pt.isec.pd.quizarena.events.EventBroadcaster;
import pt.isec.pd.quizarena.exceptions.ApiException;
import pt.isec.pd.quizarena.repositories.UserRepository;
import pt.isec.pd.quizarena.security.TokenService;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final EventBroadcaster events;

    @Autowired
    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       TokenService tokenService,
                       AuthenticationManager authenticationManager,
                       UserService userService,
                       EventBroadcaster events) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.authenticationManager = authenticationManager;
        this.userService = userService;
        this.events = events;
    }

    public AuthResponse register(RegisterRequest req) {
        String email = req.email().toLowerCase().trim();

        if (!email.endsWith("@isec.pt") && !email.endsWith("@alunos.isec.pt")) {
            events.broadcast("AUTH_REGISTER", email, "FAILURE", "Email domain not allowed");
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "EMAIL_DOMAIN_NOT_ALLOWED",
                    "Email must end with @isec.pt or @alunos.isec.pt.");
        }

        if (userRepository.existsByEmail(email)) {
            events.broadcast("AUTH_REGISTER", email, "FAILURE", "Email already registered");
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_USED",
                    "Email address is already registered.");
        }

        User user = new User(
                email,
                req.name().trim(),
                req.course().trim().toUpperCase(),
                passwordEncoder.encode(req.password()),
                "STUDENT"
        );
        user = userRepository.save(user);

        events.broadcast("AUTH_REGISTER", email, "SUCCESS", "Student account created");
        return buildAuthResponse(user);
    }

    // Credentials sent in the JSON body are checked here.
    // With HTTP Basic, Spring Security has already checked them before the controller.
    public void checkPassword(String email, String password) {
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, password));
        } catch (AuthenticationException e) {
            events.broadcast("AUTH_LOGIN", email, "FAILURE", "Wrong email or password");
            throw e; // GlobalExceptionHandler answers 401 / 403
        }
    }

    public void rejectMissingCredentials() {
        events.broadcast("AUTH_LOGIN", null, "FAILURE", "No credentials");
        throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                "Provide credentials via HTTP Basic Auth or JSON body.");
    }

    public AuthResponse login(String email) {
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            events.broadcast("AUTH_LOGIN", email, "FAILURE", "User not found");
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "User not found.");
        }

        if (user.isBlocked()) {
            events.broadcast("AUTH_LOGIN", email, "FAILURE", "User blocked");
            throw new ApiException(HttpStatus.FORBIDDEN, "USER_BLOCKED", "User account is blocked.");
        }

        events.broadcast("AUTH_LOGIN", email, "SUCCESS", "JWT issued");
        return buildAuthResponse(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        TokenData tokenData = tokenService.generateToken(user);
        return new AuthResponse(tokenData.token(), tokenData.expiresAt().toString(),
                userService.toUserResponse(user));
    }
}
