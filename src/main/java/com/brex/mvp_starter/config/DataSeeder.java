package com.brex.mvp_starter.config;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.brex.mvp_starter.entity.Card;
import com.brex.mvp_starter.entity.CardStatus;
import com.brex.mvp_starter.entity.CardTransaction;
import com.brex.mvp_starter.repository.CardRepository;
import com.brex.mvp_starter.repository.CardTransactionRepository;
import com.brex.mvp_starter.service.BillingPeriod;

import lombok.RequiredArgsConstructor;

/**
 * Dados de demonstração. Desativado no profile "test".
 * As transações do mês corrente são distribuídas entre o dia 1º e "agora",
 * então nunca ficam no futuro, seja qual for o dia em que a app sobe.
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final CardRepository cardRepository;
    private final CardTransactionRepository transactionRepository;
    private final Clock clock;

    @Override
    @Transactional
    public void run(String... args) {
        if (cardRepository.count() > 0) {
            return;
        }
        Instant now = clock.instant();
        BillingPeriod period = BillingPeriod.containing(now);
        Instant previousMonth = period.start().minus(Duration.ofDays(10));

        // 1) Cartão ativo com folga no limite
        Card ana = card("Ana Souza", "Engenharia", "5000.00", CardStatus.ACTIVE, "4821", now);
        tx(ana, "1200.00", "Amazon Web Services", within(period, now, 0.15));
        tx(ana, "210.50", "GitHub", within(period, now, 0.40));
        tx(ana, "349.90", "JetBrains", within(period, now, 0.75));
        tx(ana, "980.00", "Google Cloud", previousMonth);

        // 2) Cartão ativo próximo do limite: R$ 2.810,00 de R$ 3.000,00 (restam R$ 190,00)
        Card bruno = card("Bruno Lima", "Vendas", "3000.00", CardStatus.ACTIVE, "7390", now);
        tx(bruno, "1180.00", "LATAM Airlines", within(period, now, 0.10));
        tx(bruno, "1450.00", "Hotel Ibis Paulista", within(period, now, 0.35));
        tx(bruno, "180.00", "Uber", within(period, now, 0.60));
        tx(bruno, "900.00", "Restaurante Fogo de Chão", previousMonth);

        // 3) Cartão congelado
        Card carla = card("Carla Mendes", "Marketing", "8000.00", CardStatus.FROZEN, "1056", now);
        tx(carla, "2500.00", "Meta Ads", within(period, now, 0.20));
        tx(carla, "119.90", "Canva", within(period, now, 0.50));

        log.info("DataSeeder: {} cartões e {} transações de demonstração criados.",
                cardRepository.count(), transactionRepository.count());
    }

    private Card card(String holder, String dept, String limit, CardStatus status, String last4, Instant now) {
        Card c = new Card();
        c.setHolderName(holder);
        c.setDepartment(dept);
        c.setMonthlyLimit(new BigDecimal(limit));
        c.setStatus(status);
        c.setLast4(last4);
        c.setCreatedAt(now);
        return cardRepository.save(c);
    }

    private void tx(Card card, String amount, String merchant, Instant occurredAt) {
        CardTransaction t = new CardTransaction();
        t.setCard(card);
        t.setAmount(new BigDecimal(amount));
        t.setMerchant(merchant);
        t.setOccurredAt(occurredAt);
        t.setCreatedAt(occurredAt);
        transactionRepository.save(t);
    }

    /** Instante dentro do mês corrente, na fração indicada do tempo decorrido desde o dia 1º. */
    private static Instant within(BillingPeriod period, Instant now, double fraction) {
        long elapsed = Duration.between(period.start(), now).toSeconds();
        return period.start().plusSeconds((long) (elapsed * fraction));
    }
}
