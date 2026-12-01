package com.brex.mvp_starter.controller;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.brex.mvp_starter.entity.Card;
import com.brex.mvp_starter.entity.CardStatus;
import com.brex.mvp_starter.support.IntegrationTestBase;

class CardControllerIntegrationTest extends IntegrationTestBase {

    @Test
    @DisplayName("POST /api/cards cria cartão ACTIVE com saldo disponível igual ao limite")
    void createCard_returns201() throws Exception {
        mockMvc.perform(post("/api/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"holderName": "  Ana Souza ", "department": "Engenharia", "monthlyLimit": 5000}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", matchesPattern(".*/api/cards/\\d+$")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.holderName").value("Ana Souza"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.last4", matchesPattern("\\d{4}")))
                .andExpect(jsonPath("$.monthlyLimit").value(5000.0))
                .andExpect(jsonPath("$.spentThisMonth").value(0.0))
                .andExpect(jsonPath("$.availableThisMonth").value(5000.0));
    }

    @Test
    @DisplayName("POST /api/cards com campos inválidos retorna 400 com fieldErrors")
    void createCard_invalid_returns400() throws Exception {
        mockMvc.perform(post("/api/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"holderName": "   ", "department": "", "monthlyLimit": -10}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/cards"))
                .andExpect(jsonPath("$.fieldErrors", hasSize(3)));
    }

    @Test
    @DisplayName("POST /api/cards com limite de 3 casas decimais retorna 400")
    void createCard_tooManyDecimals_returns400() throws Exception {
        mockMvc.perform(post("/api/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"holderName": "Ana", "department": "TI", "monthlyLimit": 100.123}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("monthlyLimit"));
    }

    @Test
    @DisplayName("GET /api/cards calcula gasto só do mês corrente e o disponível")
    void listCards_showsMonthlyBalance() throws Exception {
        Card card = givenCard("3000.00", CardStatus.ACTIVE);
        givenTransaction(card, "1000.00", NOW.minusSeconds(3600));
        givenTransaction(card, "810.50", NOW.minusSeconds(7200));
        givenTransaction(card, "999.00", LAST_MONTH); // não conta
        givenCard("1000.00", CardStatus.FROZEN);

        mockMvc.perform(get("/api/cards"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(card.getId()))
                .andExpect(jsonPath("$[0].spentThisMonth").value(1810.5))
                .andExpect(jsonPath("$[0].availableThisMonth").value(1189.5))
                .andExpect(jsonPath("$[1].spentThisMonth").value(0.0))
                .andExpect(jsonPath("$[1].availableThisMonth").value(1000.0));
    }

    @Test
    @DisplayName("GET /api/cards?status=FROZEN filtra por status")
    void listCards_filterByStatus() throws Exception {
        givenCard("1000.00", CardStatus.ACTIVE);
        Card frozen = givenCard("2000.00", CardStatus.FROZEN);

        mockMvc.perform(get("/api/cards").param("status", "FROZEN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(frozen.getId()));
    }

    @Test
    @DisplayName("GET /api/cards sem cartões retorna lista vazia")
    void listCards_empty() throws Exception {
        mockMvc.perform(get("/api/cards"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("GET /api/cards/{id} inexistente retorna 404 CARD_NOT_FOUND")
    void getCard_notFound() throws Exception {
        mockMvc.perform(get("/api/cards/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CARD_NOT_FOUND"));
    }

    @Test
    @DisplayName("GET /api/cards/{id} com id não numérico retorna 400 INVALID_PARAMETER")
    void getCard_invalidId() throws Exception {
        mockMvc.perform(get("/api/cards/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));
    }

    @Test
    @DisplayName("PATCH toggle alterna ACTIVE → FROZEN → ACTIVE e persiste")
    void toggleStatus_roundTrip() throws Exception {
        Card card = givenCard("1000.00", CardStatus.ACTIVE);
        String url = "/api/cards/" + card.getId() + "/status/toggle";

        mockMvc.perform(patch(url))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FROZEN"));
        mockMvc.perform(get("/api/cards/" + card.getId()))
                .andExpect(jsonPath("$.status").value("FROZEN"));

        mockMvc.perform(patch(url))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        mockMvc.perform(get("/api/cards/" + card.getId()))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("PATCH toggle não altera o saldo gasto")
    void toggleStatus_keepsSpending() throws Exception {
        Card card = givenCard("1000.00", CardStatus.ACTIVE);
        givenTransaction(card, "400.00", NOW.minusSeconds(60));

        mockMvc.perform(patch("/api/cards/" + card.getId() + "/status/toggle"))
                .andExpect(jsonPath("$.status").value("FROZEN"))
                .andExpect(jsonPath("$.spentThisMonth").value(400.0))
                .andExpect(jsonPath("$.availableThisMonth").value(600.0));
    }

    @Test
    @DisplayName("PATCH toggle em cartão inexistente retorna 404")
    void toggleStatus_notFound() throws Exception {
        mockMvc.perform(patch("/api/cards/999999/status/toggle"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CARD_NOT_FOUND"))
                .andExpect(jsonPath("$.path", endsWith("/status/toggle")));
    }
}
