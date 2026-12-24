package pt.isec.pd.quizarena.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record UpdateEnrollmentsRequest(
        @NotNull List<@NotBlank String> subjectIds
) {}
