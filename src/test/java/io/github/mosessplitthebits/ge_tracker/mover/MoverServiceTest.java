package io.github.mosessplitthebits.ge_tracker.mover;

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

class MoverServiceTest {

    private PriceRepository repo;
    private ItemCatalog catalog;
    private MoverService service;

    @BeforeEach
    void setUp() {
        // fresh fakes before every test, so tests can't affect each other
        repo = mock(PriceRepository.class);
        catalog = mock(ItemCatalog.class);
        service = new MoverService(repo, catalog);
    }

    @Test
    void computesPercentChange() {
        // ARRANGE: tell the fake repository what to return
        Instant latest = Instant.parse("2026-12-09T12:00:00Z");
        Instant hourAgo = Instant.parse("2026-12-09T11:00:00Z");

        when(repo.findLatestFetchTime()).thenReturn(latest);
        when(repo.findLatestFetchTimeBefore(any())).thenReturn(hourAgo);

        Price oldPrice = new Price(4151, 10000L,1000L, 900L, 0L, hourAgo);
        Price newPrice = new Price(4151, 15000L, 1000L, 14000L, 0L, latest);
        when(repo.findByFetchedAt(hourAgo)).thenReturn(List.of(oldPrice));
        when(repo.findByFetchedAt(latest)).thenReturn(List.of(newPrice));



        // ACT
        List<Mover> result = service.topMovers();

        // ASSERT
        assertEquals(1, result.size());
        assertEquals(50.0, result.get(0).changePercent());

    }

    @Test
    void skipsItemWhenOldPriceIsNull() {
        // ARRANGE: tell the fake repository what to return
        Instant latest = Instant.parse("2026-12-09T12:00:00Z");
        Instant hourAgo = Instant.parse("2026-12-09T11:00:00Z");

        when(repo.findLatestFetchTime()).thenReturn(latest);
        when(repo.findLatestFetchTimeBefore(any())).thenReturn(hourAgo);

        Price oldPrice = new Price(4151, null, 0L, 0L, 0L, hourAgo);
        Price newPrice = new Price(4151, 1500L, 1000L, 90L,0L, latest);
        when(repo.findByFetchedAt(hourAgo)).thenReturn(List.of(oldPrice));
        when(repo.findByFetchedAt(latest)).thenReturn(List.of(newPrice));


        // ACT
        List<Mover> result = service.topMovers();

        // ASSERT
        assertEquals(0, result.size());

    }

    @Test
    void skipWhenOldPriceIsZero() {
        // ARRANGE: tell the fake repository what to return
        Instant latest = Instant.parse("2026-12-09T12:00:00Z");
        Instant hourAgo = Instant.parse("2026-12-09T11:00:00Z");

        when(repo.findLatestFetchTime()).thenReturn(latest);
        when(repo.findLatestFetchTimeBefore(any())).thenReturn(hourAgo);

        Price oldPrice = new Price(4151, 0L, 0L, 0l, 0L, hourAgo);
        Price newPrice = new Price(4151, 1505L, 1000L, 0L, 0L, latest);
        when(repo.findByFetchedAt(hourAgo)).thenReturn(List.of(oldPrice));
        when(repo.findByFetchedAt(latest)).thenReturn(List.of(newPrice));


        // ACT
        List<Mover> result = service.topMovers();

        // ASSERT
        assertEquals(0, result.size());

    }

    @Test
    void skipLowVolumeItems(){
        Instant hourAgo = Instant.parse("2026-12-09T11:00:00Z");
        Instant latest = Instant.parse("2026-12-09T12:00:00Z");

        when(repo.findLatestFetchTime()).thenReturn(latest);
        when(repo.findLatestFetchTimeBefore(any())).thenReturn(hourAgo);

        Price oldPrice = new Price(4151, 100L, 10L, 50l, 10L, hourAgo);
        Price newPrice = new Price(4151, 1500L, 20L, 1200L, 0L, latest);
        when(repo.findByFetchedAt(hourAgo)).thenReturn(List.of(oldPrice));
        when(repo.findByFetchedAt(latest)).thenReturn(List.of(newPrice));
        // ACT
        List<Mover> result = service.topMovers();

        // ASSERT
        assertEquals(0, result.size());
    }
}