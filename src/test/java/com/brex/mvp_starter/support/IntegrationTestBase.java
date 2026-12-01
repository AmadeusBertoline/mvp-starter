package com.brex.mvp_starter.support;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.brex.mvp_starter.entity.Card;
import com.brex.mvp_starter.entity.CardStatus;
import com.brex.mvp_starter.entity.CardTransaction;
import com.brex.mvp_starter.repository.CardRepository;
import com.brex.mvp_starter.repository.CardTransactionRepository;
import com.brex.mvp_starter.service.BillingPeriod;

/**
 * Base dos testes de integração: contexto completo + MockMvc, profile "test" (sem seeder)
 * e relógio fixo em 15/12/2026 12:00 (horário de São Paulo).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(IntegrationTestBase.FixedClockConfig.class)
public abstract class IntegrationTestBase {

    /** 2026-12-15 12:00 em America/Sao_Paulo. */
    public static final Instant NOW = Instant.parse("2026-12-15T15:00:00Z");
    /** Um instante em novembro/2026. */
    public static final Instant LAST_MONTH = Instant.parse("2026-11-20T15:00:00Z");

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(NOW, BillingPeriod.ZONE);
        }
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected CardRepository cardRepository;

    @Autowired
    protected CardTransactionRepository transactionRepository;

    @BeforeEach
    void cleanDatabase() {
        transactionRepository.deleteAll();
        cardRepository.deleteAll();
    }

    protected Card givenCard(String limit, CardStatus status) {
        Card card = new Card();
        card.setHolderName("Titular Teste");
        card.setDepartment("Engenharia");
        card.setMonthlyLimit(new BigDecimal(limit));
        card.setStatus(status);
        card.setLast4("1234");
        card.setCreatedAt(NOW);
        return cardRepository.save(card);
    }

    protected CardTransaction givenTransaction(Card card, String amount, Instant occurredAt) {
        CardTransaction tx = new CardTransaction();
        tx.setCard(card);
        tx.setAmount(new BigDecimal(amount));
        tx.setMerchant("Loja Teste");
        tx.setOccurredAt(occurredAt);
        tx.setCreatedAt(occurredAt);
        return transactionRepository.save(tx);
    }
}
