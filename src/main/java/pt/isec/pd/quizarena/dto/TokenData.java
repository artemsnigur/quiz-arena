package pt.isec.pd.quizarena.dto;

import java.time.Instant;

public record TokenData(String token, Instant expiresAt) {}
