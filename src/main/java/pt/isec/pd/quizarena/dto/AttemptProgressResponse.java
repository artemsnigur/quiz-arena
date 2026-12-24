package pt.isec.pd.quizarena.dto;

public record AttemptProgressResponse(
        String attemptId,
        String quizId,
        String status,
        int answered,
        int total
) {}
