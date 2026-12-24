package pt.isec.pd.quizarena.dto;

public record SubjectResponse(
        String id,
        String name,
        String course,
        int year
) {}
