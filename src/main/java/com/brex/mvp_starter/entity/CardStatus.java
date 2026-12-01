package com.brex.mvp_starter.entity;

public enum CardStatus {
    ACTIVE,
    FROZEN;

    public CardStatus toggle() {
        return this == ACTIVE ? FROZEN : ACTIVE;
    }
}
