package pt.isec.pd.quizarena.dto;

public record DocumentResponse(
        String id,
        String fileName,
        long sizeBytes,
        Integer pageCount,
        UploaderSummary uploadedBy,
        String subjectId,
        String roomId,
        String scope,
        String textStatus,
        String createdAt
) {}
