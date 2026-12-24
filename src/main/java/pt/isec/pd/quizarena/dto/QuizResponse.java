package pt.isec.pd.quizarena.dto;

import java.util.List;

public record QuizResponse(
        String id,
        String roomId,
        String title,
        List<String> documentIds,
        String difficulty,
        boolean devilsAdvocateMode,
        int secondsPerQuestion,
        String expiresAt,
        String status,
        int questionCount,
        QuizProgress progress,
        String createdAt
) {}
