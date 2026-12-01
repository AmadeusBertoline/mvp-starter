package com.brex.mvp_starter.dto;

import java.util.List;

/** Extrato: resumo do cartão (saldo do mês corrente) + histórico completo, do mais recente ao mais antigo. */
public record StatementResponse(CardResponse card, List<TransactionResponse> transactions) {
}
