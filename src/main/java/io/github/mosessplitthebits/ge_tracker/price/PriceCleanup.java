package io.github.mosessplitthebits.ge_tracker.price;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class PriceCleanup {

    private final PriceRepository repository;

    public PriceCleanup(PriceRepository repository) {
        this.repository = repository;
    }

    @Scheduled(fixedRate = 3_600_000) // once an hour
    public void deleteOldPrices() {
        Instant cutoff = Instant.now().minus(Duration.ofDays(7));
        int deleted = repository.deleteOlderThan(cutoff);
        System.out.println("Deleted " + deleted + " old prices");
    }
}
