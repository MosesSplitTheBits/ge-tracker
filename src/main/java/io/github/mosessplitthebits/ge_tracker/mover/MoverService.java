package io.github.mosessplitthebits.ge_tracker.mover;

import io.github.mosessplitthebits.ge_tracker.price.Price;
import io.github.mosessplitthebits.ge_tracker.price.PriceRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
public class MoverService {

    private final PriceRepository repo;

    public MoverService(PriceRepository repo) {
        this.repo = repo;
    }

    public List<Mover> topMovers() {
        Instant latest = repo.findLatestFetchTime();
        Instant hourAgo = repo.findLatestFetchTimeBefore(latest.minus(Duration.ofHours(1)));
        if (hourAgo == null) return List.of();   // not an hour of data yet

        // old prices by item id, for quick lookup
        Map<Integer, Price> old = new HashMap<>();
        for (Price p : repo.findByFetchedAt(hourAgo)) {
            old.put(p.getItemId(), p);
        }

        List<Mover> movers = new ArrayList<>();
        for (Price now : repo.findByFetchedAt(latest)) {
            Price oldPrice = old.get(now.getItemId());
            if(oldPrice == null) continue;
            Long newPriceVal = now.getHigh();
            Long oldPriceVal = oldPrice.getHigh();
            if (newPriceVal == null || oldPriceVal == null || oldPriceVal == 0) continue;
            if (now.getHighVolume() == 0 || !(newPriceVal >= 1000L && now.getHighVolume() >= 500L)) continue;

            double changePercent = ((double)(newPriceVal - oldPriceVal) / oldPriceVal*100);

            Mover newMover = new Mover(now.getItemId(), oldPriceVal, newPriceVal,changePercent);
            movers.add(newMover);

        }


        // biggest change first, up or down
        movers.sort(Comparator.comparingDouble((Mover m) -> Math.abs(m.changePercent())).reversed());
        return movers.subList(0, Math.min(20, movers.size()));
    }
}
