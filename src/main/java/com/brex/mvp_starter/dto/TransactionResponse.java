package com.brex.mvp_starter.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.brex.mvp_starter.entity.CardTransaction;

public record TransactionResponse(
        Long id,
        Long cardId,
        BigDecimal amount,
        String merchant,
        Instant occurredAt,
        Instant createdAt) {

    public static TransactionResponse of(CardTransaction tx) {
        return new TransactionResponse(
                tx.getId(),
                tx.getCard().getId(),
                tx.getAmount(),
                tx.getMerchant(),
                tx.getOccurredAt(),
                tx.getCreatedAt());
    }
}
