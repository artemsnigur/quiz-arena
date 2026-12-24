package pt.isec.pd.quizarena.dto;

import java.util.List;

public record NextQuestionResponse(
        String questionId,
        int position,
        int total,
        String text,
        List<String> options,
        String hint,
        QuestionSource source,
        String deadline
) {}
