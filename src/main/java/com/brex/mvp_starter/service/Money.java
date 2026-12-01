package com.brex.mvp_starter.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Normalização de valores monetários (escala 2). Nunca usar double para dinheiro. */
public final class Money {

    private Money() {
    }

    public static BigDecimal normalize(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_EVEN);
    }

    /** max(limit - spent, 0) */
    public static BigDecimal available(BigDecimal limit, BigDecimal spent) {
        return normalize(normalize(limit).subtract(normalize(spent)).max(BigDecimal.ZERO));
    }
}
