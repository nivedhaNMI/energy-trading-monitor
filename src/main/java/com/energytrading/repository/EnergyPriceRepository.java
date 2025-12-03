package com.energytrading.repository;

import com.energytrading.entity.EnergyPrice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EnergyPriceRepository extends JpaRepository<EnergyPrice, UUID> {

    Page<EnergyPrice> findAllByInstrumentOrderByRecordedAtDesc(String instrument, Pageable pageable);

    Optional<EnergyPrice> findTopByInstrumentOrderByRecordedAtDesc(String instrument);

    List<EnergyPrice> findAllByInstrumentAndRecordedAtAfterOrderByRecordedAtAsc(
            String instrument, LocalDateTime after
    );

    @Query("""
            SELECT AVG(p.priceEurMwh)
            FROM EnergyPrice p
            WHERE p.instrument = :instrument
              AND p.recordedAt >= :since
            """)
    Optional<Double> findAveragePriceSince(
            @Param("instrument") String instrument,
            @Param("since")      LocalDateTime since
    );

    @Query("""
            SELECT DISTINCT p.instrument
            FROM EnergyPrice p
            ORDER BY p.instrument
            """)
    List<String> findAllInstruments();
}
