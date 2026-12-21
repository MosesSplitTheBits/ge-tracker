package io.github.mosessplitthebits.ge_tracker.flip;

import io.github.mosessplitthebits.ge_tracker.price.Price;
import io.github.mosessplitthebits.ge_tracker.price.PriceRepository;
import io.github.mosessplitthebits.ge_tracker.wiki.ItemCatalog;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class FlipService {
    private final PriceRepository repo;
    private final ItemCatalog catalog;
    // constructor injection
    public FlipService(PriceRepository repo, ItemCatalog catalog){

        this.repo = repo;
        this.catalog = catalog;
    }

    //helper to convert Price -> Flip
    private Flip toFlip(Price p) {
        long margin = p.getHigh() - p.getLow();
        double roi = (double) margin / p.getLow() * 100;
        String name = catalog.nameOf(p.getItemId());
        Integer limit = catalog.limitOf(p.getItemId());
        Long profit4Hr = (limit == null) ? null : margin * limit;
        return new Flip(p.getItemId(), name, p.getHigh(), p.getLow(), margin, roi, limit, profit4Hr);
    }

    public List<Flip> topFlips() {
        return repo.findTopRoi(Limit.of(20)).stream()
                .filter(p -> p.getLow() != 0)
                .map(this::toFlip)
                .toList();
    }

    public List<Flip> topByProfit() {
        return repo.findLatestFlippable().stream()
                .map(this::toFlip)
                .filter(f->f.profitPer4h() != null)
                .sorted(Comparator.comparing(Flip::profitPer4h).reversed())
                .limit(20)
                .toList();
    }
}