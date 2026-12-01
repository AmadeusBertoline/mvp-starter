package com.brex.mvp_starter.exception;

import lombok.Getter;

/** Recurso inexistente → HTTP 404. */
@Getter
public class ResourceNotFoundException extends RuntimeException {

    private final String code;

    public ResourceNotFoundException(String code, String message) {
        super(message);
        this.code = code;
    }

    public static ResourceNotFoundException card(Long id) {
        return new ResourceNotFoundException("CARD_NOT_FOUND", "Cartão " + id + " não encontrado.");
    }
}
