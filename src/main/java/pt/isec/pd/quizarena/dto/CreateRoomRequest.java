package pt.isec.pd.quizarena.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateRoomRequest(
        @NotBlank String name,
        @NotBlank String subjectId,
        @NotBlank String visibility,
        String password
) {}
