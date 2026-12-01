package com.brex.mvp_starter.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.brex.mvp_starter.dto.CreateTransactionRequest;
import com.brex.mvp_starter.dto.TransactionResponse;
import com.brex.mvp_starter.entity.Card;
import com.brex.mvp_starter.entity.CardStatus;
import com.brex.mvp_starter.entity.CardTransaction;
import com.brex.mvp_starter.exception.BusinessRuleException;
import com.brex.mvp_starter.exception.ResourceNotFoundException;
import com.brex.mvp_starter.repository.CardRepository;
import com.brex.mvp_starter.repository.CardTransactionRepository;

/** Testes unitários das regras de compra, sem Spring (repositórios mockados). */
@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-15T15:00:00Z");

    @Mock
    private CardRepository cardRepository;
    @Mock
    private CardTransactionRepository transactionRepository;
    @Mock
    private CardService cardService;

    private TransactionService service;
    private Card card;

    @BeforeEach
    void setUp() {
        service = new TransactionService(cardRepository, transactionRepository, cardService,
                Clock.fixed(NOW, BillingPeriod.ZONE));
        card = new Card();
        card.setId(1L);
        card.setMonthlyLimit(new BigDecimal("1000.00"));
        card.setStatus(CardStatus.ACTIVE);
    }

    private void givenSpent(String spent) {
        when(cardService.spentInPeriod(eq(1L), any())).thenReturn(new BigDecimal(spent));
    }

    private void givenSaveEchoes() {
        when(transactionRepository.save(any(CardTransaction.class))).thenAnswer(inv -> {
            CardTransaction tx = inv.getArgument(0);
            tx.setId(10L);
            return tx;
        });
    }

    @Test
    void approvesPurchaseWithinLimit_andNormalizesFields() {
        when(cardRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(card));
        givenSpent("300.00");
        givenSaveEchoes();

        TransactionResponse response = service.register(1L,
                new CreateTransactionRequest(new BigDecimal("99.9"), "  Amazon  ", null));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.amount()).isEqualByComparingTo("99.90");
        assertThat(response.amount().scale()).isEqualTo(2);
        assertThat(response.merchant()).isEqualTo("Amazon");
        assertThat(response.occurredAt()).isEqualTo(NOW);
    }

    @Test
    void approvesPurchaseExactlyEqualToAvailable() {
        when(cardRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(card));
        givenSpent("600.00");
        givenSaveEchoes();

        TransactionResponse response = service.register(1L,
                new CreateTransactionRequest(new BigDecimal("400.00"), "Uber", null));

        assertThat(response.amount()).isEqualByComparingTo("400.00");
    }

    @Test
    void blocksPurchaseAboveAvailable() {
        when(cardRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(card));
        givenSpent("600.00");

        assertThatThrownBy(() -> service.register(1L,
                new CreateTransactionRequest(new BigDecimal("400.01"), "Hotel", null)))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("code").isEqualTo(BusinessRuleException.INSUFFICIENT_LIMIT);

        verify(transactionRepository, never()).save(any());
    }

    @Test
    void blocksPurchaseOnFrozenCard_withoutCheckingLimit() {
        card.setStatus(CardStatus.FROZEN);
        when(cardRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(card));

        assertThatThrownBy(() -> service.register(1L,
                new CreateTransactionRequest(new BigDecimal("1.00"), "Café", null)))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("code").isEqualTo(BusinessRuleException.CARD_FROZEN);

        verify(cardService, never()).spentInPeriod(any(), any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void rejectsFutureDateBeyondTolerance() {
        when(cardRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(card));
        Instant future = NOW.plus(TransactionService.FUTURE_TOLERANCE).plusSeconds(1);

        assertThatThrownBy(() -> service.register(1L,
                new CreateTransactionRequest(BigDecimal.TEN, "Loja", future)))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("code").isEqualTo(BusinessRuleException.INVALID_TRANSACTION_DATE);
    }

    @Test
    void acceptsSmallClockSkewWithinTolerance() {
        when(cardRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(card));
        givenSpent("0");
        givenSaveEchoes();
        Instant slightlyAhead = NOW.plusSeconds(30);

        TransactionResponse response = service.register(1L,
                new CreateTransactionRequest(BigDecimal.TEN, "Loja", slightlyAhead));

        assertThat(response.occurredAt()).isEqualTo(slightlyAhead);
    }

    @Test
    void checksLimitAgainstTheMonthOfTheTransaction() {
        when(cardRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(card));
        givenSpent("0");
        givenSaveEchoes();

        service.register(1L, new CreateTransactionRequest(BigDecimal.TEN, "Loja",
                Instant.parse("2026-11-20T12:00:00Z")));

        ArgumentCaptor<BillingPeriod> period = ArgumentCaptor.forClass(BillingPeriod.class);
        verify(cardService).spentInPeriod(eq(1L), period.capture());
        assertThat(period.getValue().month()).isEqualTo(YearMonth.of(2026, 11));
    }

    @Test
    void throwsNotFoundForUnknownCard() {
        when(cardRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.register(99L,
                new CreateTransactionRequest(BigDecimal.TEN, "Loja", null)))
                .isInstanceOf(ResourceNotFoundException.class)
                .extracting("code").isEqualTo("CARD_NOT_FOUND");
    }
}
