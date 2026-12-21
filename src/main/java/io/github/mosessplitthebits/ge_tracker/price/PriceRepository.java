package io.github.mosessplitthebits.ge_tracker.price;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

public interface PriceRepository extends JpaRepository<Price, Long> {

    List<Price> findByItemIdOrderByFetchedAtAsc(int itemId);

    @Query("""
    SELECT p FROM Price p
    WHERE p.fetchedAt = (SELECT MAX(p2.fetchedAt) FROM Price p2)
      AND p.high IS NOT NULL AND p.low IS NOT NULL
      AND p.low >= 1000
      AND p.lowVolume >= 500
      AND p.highVolume >= 500
      AND p.high > p.low
    ORDER BY (p.high - p.low) * 1.0 / p.low DESC
    """)
    List<Price> findTopRoi(Limit limit);

    @Query("""
    SELECT p FROM Price p
    WHERE p.fetchedAt = (SELECT MAX(p2.fetchedAt) FROM Price p2)
      AND p.high IS NOT NULL AND p.low IS NOT NULL
      AND p.low >= 1000
      AND p.lowVolume >= 500
      AND p.highVolume >= 500
      AND p.high > p.low
    """)
    List<Price> findLatestFlippable();

    @Query("SELECT MAX(p.fetchedAt) FROM Price p")
    Instant findLatestFetchTime();

    @Query("SELECT MAX(p.fetchedAt) FROM Price p WHERE p.fetchedAt <= :cutoff")
    Instant findLatestFetchTimeBefore(@Param("cutoff") Instant cutoff);

    List<Price> findByFetchedAt(Instant fetchedAt);

    @Modifying
    @Transactional
    @Query("DELETE FROM Price p WHERE p.fetchedAt < :cutoff")
    int deleteOlderThan(@Param("cutoff") Instant cutoff);
}
