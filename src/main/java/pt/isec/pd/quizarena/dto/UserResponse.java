package pt.isec.pd.quizarena.dto;

public record UserResponse(
        String id,
        String email,
        String name,
        String course,
        String role,
        int openRoomsCreated
) {}
