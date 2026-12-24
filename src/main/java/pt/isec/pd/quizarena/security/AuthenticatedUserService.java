package pt.isec.pd.quizarena.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import pt.isec.pd.quizarena.entities.User;
import pt.isec.pd.quizarena.exceptions.ApiException;
import pt.isec.pd.quizarena.repositories.UserRepository;

@Service
public class AuthenticatedUserService {

    private final UserRepository userRepository;

    @Autowired
    public AuthenticatedUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Missing or invalid JWT token.");
        }

        String email = authentication.getName();
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "User not found.");
        }

        if (user.isBlocked()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "USER_BLOCKED", "User account has been blocked.");
        }

        return user;
    }
}