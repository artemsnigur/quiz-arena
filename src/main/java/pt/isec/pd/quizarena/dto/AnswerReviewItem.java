package pt.isec.pd.quizarena.dto;

import java.util.List;

public record AnswerReviewItem(
        String questionId,
        int position,
        String text,
        List<String> options,
        Integer chosenOption,
        int correctOption,
        boolean correct,
        long timeMs,
        String explanation,
        String hint,
        String sourceExcerpt,
        String sourceDocumentId,
        String sourceRef
) {}
