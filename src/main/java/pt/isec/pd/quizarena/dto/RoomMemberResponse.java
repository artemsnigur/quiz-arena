package pt.isec.pd.quizarena.dto;

public record RoomMemberResponse(
        String userId,
        String name,
        String role,
        String joinedAt
) {}
