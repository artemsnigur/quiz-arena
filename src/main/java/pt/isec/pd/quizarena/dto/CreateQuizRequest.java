package pt.isec.pd.quizarena.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateQuizRequest(
        @NotBlank String title,
        @NotEmpty List<@NotBlank String> documentIds,
        @NotBlank String difficulty,
        Boolean devilsAdvocateMode,
        @Min(1) @Max(3600) int secondsPerQuestion,
        @NotBlank String expiresAt,
        @NotNull @Size(min = 1, max = 30) List<@NotNull @Valid CreateQuestionRequest> questions
) {}
