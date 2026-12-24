package pt.isec.pd.quizarena.dto;

public record LoginRequest(
        String email,
        String password
) {}
