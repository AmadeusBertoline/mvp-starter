package com.brex.mvp_starter.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brex.mvp_starter.dto.CreateTransactionRequest;
import com.brex.mvp_starter.dto.StatementResponse;
import com.brex.mvp_starter.dto.TransactionResponse;
import com.brex.mvp_starter.entity.Card;
import com.brex.mvp_starter.entity.CardTransaction;
import com.brex.mvp_starter.exception.BusinessRuleException;
import com.brex.mvp_starter.exception.ResourceNotFoundException;
import com.brex.mvp_starter.repository.CardRepository;
import com.brex.mvp_starter.repository.CardTransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TransactionService {

    /** Tolerância para diferença de relógio entre cliente e servidor. */
    static final Duration FUTURE_TOLERANCE = Duration.ofMinutes(1);

    private final CardRepository cardRepository;
    private final CardTransactionRepository transactionRepository;
    private final CardService cardService;
    private final Clock clock;

    /**
     * Registra uma compra. Ordem das regras:
     * 1) cartão existe (404); 2) cartão não está FROZEN (422); 3) data não está no futuro (422);
     * 4) valor cabe no disponível do mês da transação (422).
     */
    @Transactional
    public TransactionResponse register(Long cardId, CreateTransactionRequest request) {
        Card card = cardRepository.findByIdForUpdate(cardId)
                .orElseThrow(() -> ResourceNotFoundException.card(cardId));

        if (card.isFrozen()) {
            throw new BusinessRuleException(BusinessRuleException.CARD_FROZEN,
                    "Cartão " + cardId + " está congelado. Compras bloqueadas.");
        }

        Instant now = clock.instant();
        Instant occurredAt = request.occurredAt() != null ? request.occurredAt() : now;
        if (occurredAt.isAfter(now.plus(FUTURE_TOLERANCE))) {
            throw new BusinessRuleException(BusinessRuleException.INVALID_TRANSACTION_DATE,
                    "A data da transação não pode estar no futuro.");
        }

        BigDecimal amount = Money.normalize(request.amount());
        BillingPeriod period = BillingPeriod.containing(occurredAt);
        BigDecimal spent = cardService.spentInPeriod(cardId, period);
        BigDecimal available = Money.available(card.getMonthlyLimit(), spent);
        if (amount.compareTo(available) > 0) {
            throw new BusinessRuleException(BusinessRuleException.INSUFFICIENT_LIMIT,
                    "Limite insuficiente: valor R$ " + amount.toPlainString()
                            + " excede o disponível de R$ " + available.toPlainString()
                            + " em " + period.month() + ".");
        }

        CardTransaction tx = new CardTransaction();
        tx.setCard(card);
        tx.setAmount(amount);
        tx.setMerchant(request.merchant().trim());
        tx.setOccurredAt(occurredAt);
        tx.setCreatedAt(now);
        return TransactionResponse.of(transactionRepository.save(tx));
    }

    @Transactional(readOnly = true)
    public StatementResponse statement(Long cardId) {
        Card card = cardService.findOrThrow(cardId);
        List<TransactionResponse> transactions = transactionRepository
                .findByCardIdOrderByOccurredAtDescIdDesc(cardId).stream()
                .map(TransactionResponse::of)
                .toList();
        return new StatementResponse(cardService.toResponse(card), transactions);
    }
}
