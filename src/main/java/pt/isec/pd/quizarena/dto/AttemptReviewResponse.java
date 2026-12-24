package pt.isec.pd.quizarena.dto;

import java.util.List;

public record AttemptReviewResponse(
        String attemptId,
        String quizId,
        String status,
        int answered,
        int total,
        int correctCount,
        double score,
        long totalTimeMs,
        double averageResponseTimeMs,
        List<AnswerReviewItem> review
) {}
