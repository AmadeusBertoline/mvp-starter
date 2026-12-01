package com.brex.mvp_starter.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.brex.mvp_starter.entity.CardTransaction;

public interface CardTransactionRepository extends JpaRepository<CardTransaction, Long> {

    /** Soma no intervalo [start, end). Retorna null quando não há transações. */
    @Query("""
            select sum(t.amount) from CardTransaction t
            where t.card.id = :cardId and t.occurredAt >= :start and t.occurredAt < :end
            """)
    BigDecimal sumAmountByCardAndPeriod(@Param("cardId") Long cardId,
                                        @Param("start") Instant start,
                                        @Param("end") Instant end);

    /** Total gasto por cartão no intervalo [start, end), em uma única query (evita N+1 na listagem). */
    @Query("""
            select t.card.id as cardId, sum(t.amount) as total from CardTransaction t
            where t.occurredAt >= :start and t.occurredAt < :end
            group by t.card.id
            """)
    List<CardSpending> sumAmountGroupedByCard(@Param("start") Instant start, @Param("end") Instant end);

    List<CardTransaction> findByCardIdOrderByOccurredAtDescIdDesc(Long cardId);
}
