package com.brex.mvp_starter.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateCardRequest(
        @NotBlank(message = "é obrigatório")
        @Size(max = 120, message = "deve ter no máximo 120 caracteres")
        String holderName,

        @NotBlank(message = "é obrigatório")
        @Size(max = 80, message = "deve ter no máximo 80 caracteres")
        String department,

        @NotNull(message = "é obrigatório")
        @Positive(message = "deve ser maior que 0")
        @Digits(integer = 13, fraction = 2, message = "deve ter no máximo 2 casas decimais")
        BigDecimal monthlyLimit) {
}
