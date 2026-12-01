package com.brex.mvp_starter.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.brex.mvp_starter.entity.Card;
import com.brex.mvp_starter.entity.CardStatus;
import com.brex.mvp_starter.service.Money;

public record CardResponse(
        Long id,
        String holderName,
        String department,
        String last4,
        BigDecimal monthlyLimit,
        CardStatus status,
        BigDecimal spentThisMonth,
        BigDecimal availableThisMonth,
        Instant createdAt) {

    public static CardResponse of(Card card, BigDecimal spentThisMonth) {
        BigDecimal spent = Money.normalize(spentThisMonth);
        return new CardResponse(
                card.getId(),
                card.getHolderName(),
                card.getDepartment(),
                card.getLast4(),
                Money.normalize(card.getMonthlyLimit()),
                card.getStatus(),
                spent,
                Money.available(card.getMonthlyLimit(), spent),
                card.getCreatedAt());
    }
}
