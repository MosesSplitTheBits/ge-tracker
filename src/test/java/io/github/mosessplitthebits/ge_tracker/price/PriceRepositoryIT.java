package io.github.mosessplitthebits.ge_tracker.price;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.Limit;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
class PriceRepositoryIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    // Fixed timestamps keep the tests deterministic.
    static final Instant OLD = Instant.parse("2026-12-19T10:00:00Z");
    static final Instant LATEST = Instant.parse("2026-12-19T10:05:00Z");

    @Autowired
    PriceRepository repository;

    // Helper: an item that passes every filter, with the given buy (low) and sell (high) price.
    private Price price(int itemId, long high, long low, Instant fetchedAt) {
        return new Price(itemId, high, 1000L, low, 1000L, fetchedAt);
    }

    private List<Integer> topRoiItemIds(int limit) {
        return repository.findTopRoi(Limit.of(limit)).stream()
                .map(Price::getItemId)
                .toList();
    }

    @Test
    void startsWithEmptyTable() {
        assertThat(repository.count()).isZero();
    }

    @Test
    void findTopRoi_sortsByRoiHighestFirst() {
        repository.saveAll(List.of(
                price(1, 1_200, 1_000, LATEST),   // ROI 20%
                price(2, 1_500, 1_000, LATEST),   // ROI 50%
                price(3, 11_000, 10_000, LATEST)  // ROI 10%
        ));

        assertThat(topRoiItemIds(10)).containsExactly(2, 1, 3);
    }

    @Test
    void findTopRoi_excludesItemsCheaperThan1000gp() {
        repository.saveAll(List.of(
                price(1, 1_200, 1_000, LATEST),   // exactly 1000: kept
                price(2, 1_500, 999, LATEST)      // 999: too cheap
        ));

        assertThat(topRoiItemIds(10)).containsExactly(1);
    }

    @Test
    void findTopRoi_excludesItemsWithLowVolumeOnEitherSide() {
        repository.saveAll(List.of(
                new Price(1, 1_200L, 500L, 1_000L, 500L, LATEST),  // exactly 500 both sides: kept
                new Price(2, 1_500L, 499L, 1_000L, 1_000L, LATEST), // few sellers
                new Price(3, 1_500L, 1_000L, 1_000L, 499L, LATEST)  // few buyers
        ));

        assertThat(topRoiItemIds(10)).containsExactly(1);
    }

    @Test
    void findTopRoi_excludesItemsWithMissingPrice() {
        repository.saveAll(List.of(
                price(1, 1_200, 1_000, LATEST),
                new Price(2, null, 1_000L, 1_000L, 1_000L, LATEST)  // no recent sell price
        ));

        assertThat(topRoiItemIds(10)).containsExactly(1);
    }

    @Test
    void findTopRoi_onlyUsesLatestSnapshot() {
        repository.saveAll(List.of(
                price(1, 5_000, 1_000, OLD),      // great ROI, but stale
                price(2, 1_200, 1_000, LATEST)
        ));

        assertThat(topRoiItemIds(10)).containsExactly(2);
    }

    @Test
    void findTopRoi_respectsLimit() {
        repository.saveAll(List.of(
                price(1, 1_100, 1_000, LATEST),   // ROI 10%
                price(2, 1_200, 1_000, LATEST),   // ROI 20%
                price(3, 1_300, 1_000, LATEST)    // ROI 30%
        ));

        assertThat(topRoiItemIds(2)).containsExactly(3, 2);
    }
}
