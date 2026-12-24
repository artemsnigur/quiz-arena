package pt.isec.pd.quizarena.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateQuestionRequest(
        @NotBlank String text,
        @NotNull @Size(min = 4, max = 4) List<@NotBlank String> options,
        @Min(0) @Max(3) int correctOption,
        @NotBlank String explanation,
        String hint,
        @NotBlank String sourceExcerpt,
        @NotBlank String sourceRef,
        @NotBlank String sourceDocumentId
) {}
