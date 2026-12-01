package com.brex.mvp_starter.exception;

import java.time.Instant;
import java.util.List;

/** Corpo padrão de erro retornado por todos os endpoints. */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String code,
        String message,
        String path,
        List<FieldErrorDetail> fieldErrors) {

    public record FieldErrorDetail(String field, String message) {
    }
}
