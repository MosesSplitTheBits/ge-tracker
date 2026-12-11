package io.github.mosessplitthebits.ge_tracker;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MoverServiceTest {

    @Test
    void computesPercentChange() {
        // ARRANGE: a fake repository that returns what we tell it
        PriceRepository repo = mock(PriceRepository.class);
        Instant latest = Instant.parse("2026-12-09T12:00:00Z");
        Instant hourAgo = Instant.parse("2026-12-09T11:00:00Z");

        when(repo.findLatestFetchTime()).thenReturn(latest);
        when(repo.findLatestFetchTimeBefore(any())).thenReturn(hourAgo);

        Price oldPrice = new Price(4151, 1000L,0L, 900L, 0L, hourAgo);
        Price newPrice = new Price(4151, 1500L, 0L, 0L, 0L, latest);
        when(repo.findByFetchedAt(hourAgo)).thenReturn(List.of(oldPrice));
        when(repo.findByFetchedAt(latest)).thenReturn(List.of(newPrice));


        // ACT
        List<Mover> result = new MoverService(repo).topMovers();

        // ASSERT
        assertEquals(1, result.size());
        assertEquals(50.0, result.get(0).changePercent());

    }

    @Test
    void skipsItemWhenOldPriceIsNull() {
        // ARRANGE: a fake repository that returns what we tell it
        PriceRepository repo = mock(PriceRepository.class);
        Instant latest = Instant.parse("2026-12-09T12:00:00Z");
        Instant hourAgo = Instant.parse("2026-12-09T11:00:00Z");

        when(repo.findLatestFetchTime()).thenReturn(latest);
        when(repo.findLatestFetchTimeBefore(any())).thenReturn(hourAgo);

        Price oldPrice = new Price(4151, null, 0L, 0L, 0L, hourAgo);
        Price newPrice = new Price(4151, 150L, 0L, 90L,0L, latest);
        when(repo.findByFetchedAt(hourAgo)).thenReturn(List.of(oldPrice));
        when(repo.findByFetchedAt(latest)).thenReturn(List.of(newPrice));


        // ACT
        List<Mover> result = new MoverService(repo).topMovers();

        // ASSERT
        assertEquals(0, result.size());

    }

    @Test
    void skipWhenOldPriceIsZero() {
        // ARRANGE: a fake repository that returns what we tell it
        PriceRepository repo = mock(PriceRepository.class);
        Instant latest = Instant.parse("2026-12-09T12:00:00Z");
        Instant hourAgo = Instant.parse("2026-12-09T11:00:00Z");

        when(repo.findLatestFetchTime()).thenReturn(latest);
        when(repo.findLatestFetchTimeBefore(any())).thenReturn(hourAgo);

        Price oldPrice = new Price(4151, 0L, 0L, 0l, 0L, hourAgo);
        Price newPrice = new Price(4151, 150L, 0L, 0L, 0L, latest);
        when(repo.findByFetchedAt(hourAgo)).thenReturn(List.of(oldPrice));
        when(repo.findByFetchedAt(latest)).thenReturn(List.of(newPrice));


        // ACT
        List<Mover> result = new MoverService(repo).topMovers();

        // ASSERT
        assertEquals(0, result.size());

    }
}