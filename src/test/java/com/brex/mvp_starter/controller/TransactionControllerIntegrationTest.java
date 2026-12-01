package com.brex.mvp_starter.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import com.brex.mvp_starter.entity.Card;
import com.brex.mvp_starter.entity.CardStatus;
import com.brex.mvp_starter.support.IntegrationTestBase;

class TransactionControllerIntegrationTest extends IntegrationTestBase {

    private ResultActions purchase(Long cardId, String json) throws Exception {
        return mockMvc.perform(post("/api/cards/" + cardId + "/transactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    // ---------- Compra aprovada ----------

    @Test
    @DisplayName("Compra dentro do limite é aprovada (201) e atualiza o saldo")
    void approvedPurchase() throws Exception {
        Card card = givenCard("1000.00", CardStatus.ACTIVE);

        purchase(card.getId(), """
                {"amount": 250.75, "merchant": " Amazon "}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.cardId").value(card.getId()))
                .andExpect(jsonPath("$.amount").value(250.75))
                .andExpect(jsonPath("$.merchant").value("Amazon"))
                .andExpect(jsonPath("$.occurredAt").value("2026-12-15T15:00:00Z"));

        mockMvc.perform(get("/api/cards/" + card.getId()))
                .andExpect(jsonPath("$.spentThisMonth").value(250.75))
                .andExpect(jsonPath("$.availableThisMonth").value(749.25));
    }

    @Test
    @DisplayName("Compra com valor exatamente igual ao disponível é aprovada e zera o saldo")
    void purchaseEqualToAvailable_isApproved() throws Exception {
        Card card = givenCard("1000.00", CardStatus.ACTIVE);
        givenTransaction(card, "600.00", NOW.minusSeconds(60));

        purchase(card.getId(), """
                {"amount": 400.00, "merchant": "Uber"}
                """)
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/cards/" + card.getId()))
                .andExpect(jsonPath("$.availableThisMonth").value(0.0));
    }

    @Test
    @DisplayName("Compra com occurredAt explícito no passado do mês corrente é aceita")
    void purchaseWithExplicitPastDate() throws Exception {
        Card card = givenCard("1000.00", CardStatus.ACTIVE);

        purchase(card.getId(), """
                {"amount": 10, "merchant": "Padaria", "occurredAt": "2026-12-02T10:00:00Z"}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.occurredAt").value("2026-12-02T10:00:00Z"));
    }

    // ---------- Bloqueio por limite excedido ----------

    @Test
    @DisplayName("Compra acima do disponível é bloqueada (422 INSUFFICIENT_LIMIT) e não é persistida")
    void exceedsLimit_isBlocked() throws Exception {
        Card card = givenCard("1000.00", CardStatus.ACTIVE);
        givenTransaction(card, "600.00", NOW.minusSeconds(60));

        purchase(card.getId(), """
                {"amount": 400.01, "merchant": "Hotel"}
                """)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_LIMIT"))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.message", containsString("400.00")));

        assertThat(transactionRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("Compra maior que o limite mensal inteiro é bloqueada")
    void exceedsWholeLimit_isBlocked() throws Exception {
        Card card = givenCard("500.00", CardStatus.ACTIVE);

        purchase(card.getId(), """
                {"amount": 500.01, "merchant": "Notebook"}
                """)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_LIMIT"));
    }

    @Test
    @DisplayName("Gastos do mês anterior não consomem o limite do mês corrente")
    void previousMonthSpending_doesNotCount() throws Exception {
        Card card = givenCard("1000.00", CardStatus.ACTIVE);
        givenTransaction(card, "1000.00", LAST_MONTH);

        purchase(card.getId(), """
                {"amount": 1000.00, "merchant": "AWS"}
                """)
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Compra retroativa é validada contra o gasto do mês dela")
    void retroactivePurchase_usesItsOwnMonth() throws Exception {
        Card card = givenCard("1000.00", CardStatus.ACTIVE);
        givenTransaction(card, "900.00", LAST_MONTH);

        purchase(card.getId(), """
                {"amount": 200, "merchant": "Retroativa", "occurredAt": "2026-11-25T12:00:00Z"}
                """)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_LIMIT"))
                .andExpect(jsonPath("$.message", containsString("2026-11")));
    }

    // ---------- Bloqueio por cartão congelado ----------

    @Test
    @DisplayName("Compra em cartão FROZEN é bloqueada (422 CARD_FROZEN) e não é persistida")
    void frozenCard_isBlocked() throws Exception {
        Card card = givenCard("1000.00", CardStatus.FROZEN);

        purchase(card.getId(), """
                {"amount": 10, "merchant": "Café"}
                """)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("CARD_FROZEN"));

        assertThat(transactionRepository.count()).isZero();
    }

    @Test
    @DisplayName("FROZEN tem precedência sobre limite excedido")
    void frozenCard_takesPrecedenceOverLimit() throws Exception {
        Card card = givenCard("100.00", CardStatus.FROZEN);

        purchase(card.getId(), """
                {"amount": 99999, "merchant": "Loja"}
                """)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("CARD_FROZEN"));
    }

    // ---------- Alternância de status integrada às compras ----------

    @Test
    @DisplayName("Congelar bloqueia compras e descongelar libera novamente")
    void toggleStatus_controlsPurchases() throws Exception {
        Card card = givenCard("1000.00", CardStatus.ACTIVE);
        String toggle = "/api/cards/" + card.getId() + "/status/toggle";
        String body = """
                {"amount": 50, "merchant": "Livraria"}
                """;

        mockMvc.perform(patch(toggle)).andExpect(jsonPath("$.status").value("FROZEN"));
        purchase(card.getId(), body)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("CARD_FROZEN"));

        mockMvc.perform(patch(toggle)).andExpect(jsonPath("$.status").value("ACTIVE"));
        purchase(card.getId(), body).andExpect(status().isCreated());

        assertThat(transactionRepository.count()).isEqualTo(1);
    }

    // ---------- Validações de payload / datas ----------

    @Test
    @DisplayName("occurredAt no futuro retorna 422 INVALID_TRANSACTION_DATE")
    void futureDate_isRejected() throws Exception {
        Card card = givenCard("1000.00", CardStatus.ACTIVE);

        purchase(card.getId(), """
                {"amount": 10, "merchant": "Loja", "occurredAt": "2026-12-16T15:00:00Z"}
                """)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSACTION_DATE"));
    }

    @Test
    @DisplayName("Valor zero, negativo ou com 3 casas decimais e merchant em branco retornam 400")
    void invalidPayload_returns400() throws Exception {
        Card card = givenCard("1000.00", CardStatus.ACTIVE);

        purchase(card.getId(), """
                {"amount": 0, "merchant": "Loja"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("amount"));

        purchase(card.getId(), """
                {"amount": -5, "merchant": "Loja"}
                """)
                .andExpect(status().isBadRequest());

        purchase(card.getId(), """
                {"amount": 10.001, "merchant": "Loja"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("amount"));

        purchase(card.getId(), """
                {"amount": 10, "merchant": "  "}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("merchant"));

        assertThat(transactionRepository.count()).isZero();
    }

    @Test
    @DisplayName("JSON malformado retorna 400 MALFORMED_REQUEST")
    void malformedJson_returns400() throws Exception {
        Card card = givenCard("1000.00", CardStatus.ACTIVE);

        purchase(card.getId(), "{\"amount\": \"abc\", ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    @DisplayName("Compra em cartão inexistente retorna 404")
    void unknownCard_returns404() throws Exception {
        purchase(999999L, """
                {"amount": 10, "merchant": "Loja"}
                """)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CARD_NOT_FOUND"));
    }

    // ---------- Extrato ----------

    @Test
    @DisplayName("Extrato lista todas as transações da mais recente para a mais antiga, com o resumo do cartão")
    void statement_isOrderedDesc() throws Exception {
        Card card = givenCard("1000.00", CardStatus.ACTIVE);
        givenTransaction(card, "100.00", NOW.minusSeconds(7200));
        givenTransaction(card, "50.00", LAST_MONTH);
        givenTransaction(card, "25.00", NOW.minusSeconds(60));

        mockMvc.perform(get("/api/cards/" + card.getId() + "/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.card.id").value(card.getId()))
                .andExpect(jsonPath("$.card.spentThisMonth").value(125.0))
                .andExpect(jsonPath("$.transactions", hasSize(3)))
                .andExpect(jsonPath("$.transactions[0].amount").value(25.0))
                .andExpect(jsonPath("$.transactions[1].amount").value(100.0))
                .andExpect(jsonPath("$.transactions[2].amount").value(50.0));
    }

    @Test
    @DisplayName("Extrato de cartão sem transações retorna lista vazia")
    void statement_empty() throws Exception {
        Card card = givenCard("1000.00", CardStatus.ACTIVE);

        mockMvc.perform(get("/api/cards/" + card.getId() + "/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactions", hasSize(0)))
                .andExpect(jsonPath("$.card.availableThisMonth").value(1000.0));
    }

    @Test
    @DisplayName("Extrato de cartão inexistente retorna 404")
    void statement_unknownCard() throws Exception {
        mockMvc.perform(get("/api/cards/999999/transactions"))
                .andExpect(status().isNotFound());
    }
}
