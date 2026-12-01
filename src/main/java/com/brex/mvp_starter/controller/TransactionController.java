package com.brex.mvp_starter.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.brex.mvp_starter.dto.CreateTransactionRequest;
import com.brex.mvp_starter.dto.StatementResponse;
import com.brex.mvp_starter.dto.TransactionResponse;
import com.brex.mvp_starter.service.TransactionService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/cards/{cardId}/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse register(@PathVariable Long cardId,
                                        @Valid @RequestBody CreateTransactionRequest request) {
        return transactionService.register(cardId, request);
    }

    @GetMapping
    public StatementResponse statement(@PathVariable Long cardId) {
        return transactionService.statement(cardId);
    }
}
