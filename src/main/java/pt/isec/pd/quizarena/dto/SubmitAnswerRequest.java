package pt.isec.pd.quizarena.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record SubmitAnswerRequest(
        @NotBlank String questionId,
        @Min(0) @Max(3) int chosenOption
) {}
