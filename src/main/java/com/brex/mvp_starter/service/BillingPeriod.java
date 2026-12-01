package com.brex.mvp_starter.service;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;

/** Mês civil de faturamento, no intervalo semiaberto [start, end), calculado no fuso de São Paulo. */
public record BillingPeriod(YearMonth month, Instant start, Instant end) {

    public static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    public static BillingPeriod containing(Instant instant) {
        YearMonth month = YearMonth.from(instant.atZone(ZONE));
        Instant start = month.atDay(1).atStartOfDay(ZONE).toInstant();
        Instant end = month.plusMonths(1).atDay(1).atStartOfDay(ZONE).toInstant();
        return new BillingPeriod(month, start, end);
    }
}
