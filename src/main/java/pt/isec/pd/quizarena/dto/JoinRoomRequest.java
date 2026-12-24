package pt.isec.pd.quizarena.dto;

import jakarta.validation.constraints.NotBlank;

public record JoinRoomRequest(
        @NotBlank String code,
        String password
) {}
