package com.brex.mvp_starter.dto;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * @param occurredAt opcional (ISO-8601, ex.: 2026-12-01T13:45:00Z). Se omitido, usa o horário do servidor.
 */
public record CreateTransactionRequest(
        @NotNull(message = "é obrigatório")
        @Positive(message = "deve ser maior que 0")
        @Digits(integer = 13, fraction = 2, message = "deve ter no máximo 2 casas decimais")
        BigDecimal amount,

        @NotBlank(message = "é obrigatório")
        @Size(max = 120, message = "deve ter no máximo 120 caracteres")
        String merchant,

        Instant occurredAt) {
}
