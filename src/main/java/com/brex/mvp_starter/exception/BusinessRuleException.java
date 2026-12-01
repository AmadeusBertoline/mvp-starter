package com.brex.mvp_starter.exception;

import lombok.Getter;

/** Violação de regra de negócio → HTTP 422. */
@Getter
public class BusinessRuleException extends RuntimeException {

    public static final String CARD_FROZEN = "CARD_FROZEN";
    public static final String INSUFFICIENT_LIMIT = "INSUFFICIENT_LIMIT";
    public static final String INVALID_TRANSACTION_DATE = "INVALID_TRANSACTION_DATE";

    private final String code;

    public BusinessRuleException(String code, String message) {
        super(message);
        this.code = code;
    }
}
