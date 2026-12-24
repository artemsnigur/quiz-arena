package pt.isec.pd.quizarena.dto;

public record QuestionSource(
        String documentId,
        String fileName,
        String ref,
        String excerpt
) {}
