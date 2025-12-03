package com.energytrading.repository;

import com.energytrading.entity.TradingSignal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface TradingSignalRepository extends JpaRepository<TradingSignal, UUID> {

    Page<TradingSignal> findAllByOrderByTriggeredAtDesc(Pageable pageable);

    Page<TradingSignal> findAllByInstrumentOrderByTriggeredAtDesc(String instrument, Pageable pageable);

    Page<TradingSignal> findAllBySignalTypeOrderByTriggeredAtDesc(
            TradingSignal.SignalType signalType, Pageable pageable
    );

    List<TradingSignal> findAllByAcknowledgedFalseOrderByTriggeredAtDesc();

    long countByAcknowledgedFalse();

    long countBySignalTypeAndTriggeredAtAfter(
            TradingSignal.SignalType type, LocalDateTime after
    );

    @Modifying
    @Query("UPDATE TradingSignal s SET s.acknowledged = true WHERE s.id = :id")
    int acknowledgeSignal(@Param("id") UUID id);
}
