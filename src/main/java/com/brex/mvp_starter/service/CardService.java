package com.brex.mvp_starter.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brex.mvp_starter.dto.CardResponse;
import com.brex.mvp_starter.dto.CreateCardRequest;
import com.brex.mvp_starter.entity.Card;
import com.brex.mvp_starter.entity.CardStatus;
import com.brex.mvp_starter.exception.ResourceNotFoundException;
import com.brex.mvp_starter.repository.CardRepository;
import com.brex.mvp_starter.repository.CardSpending;
import com.brex.mvp_starter.repository.CardTransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CardService {

    private final CardRepository cardRepository;
    private final CardTransactionRepository transactionRepository;
    private final Clock clock;

    @Transactional
    public CardResponse create(CreateCardRequest request) {
        Card card = new Card();
        card.setHolderName(request.holderName().trim());
        card.setDepartment(request.department().trim());
        card.setMonthlyLimit(Money.normalize(request.monthlyLimit()));
        card.setStatus(CardStatus.ACTIVE);
        card.setLast4(String.format("%04d", ThreadLocalRandom.current().nextInt(10_000)));
        card.setCreatedAt(clock.instant());
        return CardResponse.of(cardRepository.save(card), BigDecimal.ZERO);
    }

    /** Lista cartões com saldo do mês corrente. Filtros opcionais por status e departamento (case-insensitive). */
    @Transactional(readOnly = true)
    public List<CardResponse> list(CardStatus status, String department) {
        BillingPeriod period = currentPeriod();
        Map<Long, BigDecimal> spentByCard = transactionRepository
                .sumAmountGroupedByCard(period.start(), period.end()).stream()
                .collect(Collectors.toMap(CardSpending::getCardId, CardSpending::getTotal));

        String dept = department == null || department.isBlank() ? null : department.trim();
        return cardRepository.findAll(Sort.by("id")).stream()
                .filter(c -> status == null || c.getStatus() == status)
                .filter(c -> dept == null || c.getDepartment().equalsIgnoreCase(dept))
                .map(c -> CardResponse.of(c, spentByCard.getOrDefault(c.getId(), BigDecimal.ZERO)))
                .toList();
    }

    @Transactional(readOnly = true)
    public CardResponse get(Long id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional
    public CardResponse toggleStatus(Long id) {
        Card card = findOrThrow(id);
        card.toggleStatus();
        return toResponse(card);
    }

    /** Monta a resposta com o gasto do mês corrente. */
    @Transactional(readOnly = true)
    public CardResponse toResponse(Card card) {
        return CardResponse.of(card, spentInPeriod(card.getId(), currentPeriod()));
    }

    @Transactional(readOnly = true)
    public Card findOrThrow(Long id) {
        return cardRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.card(id));
    }

    @Transactional(readOnly = true)
    public BigDecimal spentInPeriod(Long cardId, BillingPeriod period) {
        return Money.normalize(transactionRepository.sumAmountByCardAndPeriod(cardId, period.start(), period.end()));
    }

    private BillingPeriod currentPeriod() {
        return BillingPeriod.containing(clock.instant());
    }
}
