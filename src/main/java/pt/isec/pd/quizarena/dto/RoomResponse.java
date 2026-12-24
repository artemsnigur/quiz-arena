package pt.isec.pd.quizarena.dto;

public record RoomResponse(
        String id,
        String code,
        String name,
        SubjectResponse subject,
        String visibility,
        String status,
        String hostId,
        int memberCount,
        String openQuizId,
        String createdAt,
        String expiresAt,
        boolean publishDecisionPending,
        boolean generatingQuiz
) {}
