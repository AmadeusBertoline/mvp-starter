package com.brex.mvp_starter.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.brex.mvp_starter.entity.Card;

import jakarta.persistence.LockModeType;

public interface CardRepository extends JpaRepository<Card, Long> {

    /** Trava a linha do cartão para serializar compras concorrentes contra o mesmo limite. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Card c where c.id = :id")
    Optional<Card> findByIdForUpdate(@Param("id") Long id);
}
