package com.brex.mvp_starter.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;

import org.junit.jupiter.api.Test;

import com.brex.mvp_starter.entity.Card;
import com.brex.mvp_starter.entity.CardStatus;

/** Testes unitários puros (JUnit) das regras de domínio: status, período de faturamento e dinheiro. */
class DomainRulesTest {

    @Test
    void cardStatusToggleAlternates() {
        assertThat(CardStatus.ACTIVE.toggle()).isEqualTo(CardStatus.FROZEN);
        assertThat(CardStatus.FROZEN.toggle()).isEqualTo(CardStatus.ACTIVE);
    }

    @Test
    void cardToggleTwiceReturnsToOriginal() {
        Card card = new Card();
        assertThat(card.getStatus()).isEqualTo(CardStatus.ACTIVE);
        card.toggleStatus();
        assertThat(card.isFrozen()).isTrue();
        card.toggleStatus();
        assertThat(card.isFrozen()).isFalse();
    }

    @Test
    void billingPeriodUsesSaoPauloTimezone() {
        // 01/12/2026 00:00 em São Paulo (UTC-3) = 03:00Z
        BillingPeriod november = BillingPeriod.containing(Instant.parse("2026-12-01T02:59:59Z"));
        BillingPeriod december = BillingPeriod.containing(Instant.parse("2026-12-01T03:00:00Z"));

        assertThat(november.month()).isEqualTo(YearMonth.of(2026, 11));
        assertThat(december.month()).isEqualTo(YearMonth.of(2026, 12));
        assertThat(december.start()).isEqualTo(Instant.parse("2026-12-01T03:00:00Z"));
        assertThat(december.end()).isEqualTo(Instant.parse("2027-01-01T03:00:00Z"));
        assertThat(november.end()).isEqualTo(december.start());
    }

    @Test
    void moneyAvailableIsNeverNegative() {
        assertThat(Money.available(new BigDecimal("1000"), new BigDecimal("250.5")))
                .isEqualByComparingTo("749.50");
        assertThat(Money.available(new BigDecimal("1000"), new BigDecimal("1200")))
                .isEqualByComparingTo("0.00");
        assertThat(Money.available(new BigDecimal("1000"), null))
                .isEqualByComparingTo("1000.00");
    }

    @Test
    void moneyNormalizeUsesScaleTwo() {
        assertThat(Money.normalize(new BigDecimal("10")).toPlainString()).isEqualTo("10.00");
        assertThat(Money.normalize(null).toPlainString()).isEqualTo("0.00");
    }
}
