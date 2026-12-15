package io.github.mosessplitthebits.ge_tracker.flip;

import io.github.mosessplitthebits.ge_tracker.price.Price;
import io.github.mosessplitthebits.ge_tracker.price.PriceRepository;
import io.github.mosessplitthebits.ge_tracker.wiki.ItemCatalog;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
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

    public List<Flip> topFlips() {
        // 1. get prices from repo.findTopRoi(Limit.of(20))
        // 2. map each Price -> Flip (margin + roi, guard low == 0)
        // 3. return the list
        List<Flip> result = new ArrayList<>();
        List<Price> prices = repo.findTopRoi(Limit.of(20));
        for(Price p : prices){
            if(p.getLow() == 0) continue;
            long margin = p.getHigh() - p.getLow();
            double roi = (double) margin / p.getLow() * 100;
            String name = catalog.nameOf(p.getItemId());
            Integer limit = catalog.limitOf(p.getItemId());
            Long profit4Hr = (limit == null) ? null : margin * limit;
            Flip newFlip = new Flip(p.getItemId(), name, p.getHigh(),p.getLow(),margin,roi, limit, profit4Hr);
            result.add(newFlip);
        }

        return result;
    }
}