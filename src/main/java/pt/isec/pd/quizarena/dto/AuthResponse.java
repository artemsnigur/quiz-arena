package pt.isec.pd.quizarena.dto;

public record AuthResponse(
        String token,
        String expiresAt,
        UserResponse user
) {}
