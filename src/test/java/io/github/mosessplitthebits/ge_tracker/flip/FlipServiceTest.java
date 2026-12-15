package io.github.mosessplitthebits.ge_tracker.flip;

import io.github.mosessplitthebits.ge_tracker.price.Price;
import io.github.mosessplitthebits.ge_tracker.price.PriceRepository;
import io.github.mosessplitthebits.ge_tracker.wiki.ItemCatalog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class FlipServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-09T12:00:00Z");

    private PriceRepository repo;
    private ItemCatalog catalog;
    private FlipService service;

    @BeforeEach
    void setUp() {
        // fresh fakes before every test, so tests can't affect each other
        repo = mock(PriceRepository.class);
        catalog = mock(ItemCatalog.class);
        service = new FlipService(repo, catalog);
    }

    @Test
    void skipsItemWhenLowIsZero() {
        // ARRANGE: one item that would divide by zero, one normal item
        Price zeroLow = new Price(4151, 1500L, 1000L, 0L, 1000L, NOW);
        Price normal = new Price(11802, 1500L, 1000L, 1000L, 1000L, NOW);
        when(repo.findTopRoi(any())).thenReturn(List.of(zeroLow, normal));

        // ACT
        List<Flip> result = service.topFlips();

        // ASSERT: only the bad item is dropped
        assertEquals(1, result.size());
        assertEquals(11802, result.get(0).itemId());
    }

    @Test
    void calculatesRoiFromMargin() {
        // ARRANGE: buy at 1000, sell at 1250
        Price price = new Price(4151, 1250L, 1000L, 1000L, 1000L, NOW);
        when(repo.findTopRoi(any())).thenReturn(List.of(price));

        // ACT
        List<Flip> result = service.topFlips();

        // ASSERT: margin = 1250 - 1000, roi = 250 / 1000 * 100
        assertEquals(1, result.size());
        assertEquals(250, result.get(0).margin());
        assertEquals(25.0, result.get(0).roiPercent(), 0.001);
    }

    // The sorting itself happens in the SQL of PriceRepository.findTopRoi (ORDER BY ... DESC).
    // The repository is a fake here, so this only checks that the service keeps that order.
    @Test
    void keepsRoiDescendingOrderFromRepository() {
        // ARRANGE: roi 50%, 20%, 10%, while the margins go up (500, 2000, 10000)
        Price roi50 = new Price(2, 1500L, 1000L, 1000L, 1000L, NOW);
        Price roi20 = new Price(3, 12000L, 1000L, 10000L, 1000L, NOW);
        Price roi10 = new Price(1, 110000L, 1000L, 100000L, 1000L, NOW);
        when(repo.findTopRoi(any())).thenReturn(List.of(roi50, roi20, roi10));

        // ACT
        List<Flip> result = service.topFlips();

        // ASSERT
        assertEquals(List.of(2, 3, 1), result.stream().map(Flip::itemId).toList());
    }
}
