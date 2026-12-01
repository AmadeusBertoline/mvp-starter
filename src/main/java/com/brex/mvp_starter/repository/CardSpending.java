package com.brex.mvp_starter.repository;

import java.math.BigDecimal;

/** Projeção do total gasto por cartão em um período. */
public interface CardSpending {
    Long getCardId();

    BigDecimal getTotal();
}
