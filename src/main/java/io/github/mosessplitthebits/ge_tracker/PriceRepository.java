package io.github.mosessplitthebits.ge_tracker;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PriceRepository extends JpaRepository<Price, Long> {

    List<Price> findByItemIdOrderByFetchedAtAsc(int itemId);

    @Query("""
    SELECT p FROM Price p
    WHERE p.fetchedAt = (SELECT MAX(p2.fetchedAt) FROM Price p2)
      AND p.high IS NOT NULL AND p.low IS NOT NULL
    ORDER BY (p.high - p.low) DESC
    """)
    List<Price> findTopMargins(Limit limit);
}
