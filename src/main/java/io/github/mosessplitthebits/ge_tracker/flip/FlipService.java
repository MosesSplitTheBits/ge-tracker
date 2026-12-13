package io.github.mosessplitthebits.ge_tracker.flip;

import io.github.mosessplitthebits.ge_tracker.price.Price;
import io.github.mosessplitthebits.ge_tracker.price.PriceRepository;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class FlipService {
    private final PriceRepository repo;
    // constructor injection
    public FlipService(PriceRepository repo){
        this.repo = repo;
    }

    public List<Flip> topFlips() {
        // 1. get prices from repo.findTopMargins(Limit.of(20))
        // 2. map each Price -> Flip (margin + roi, guard low == 0)
        // 3. return the list
        List<Flip> result = new ArrayList<>();
        List<Price> prices = repo.findTopRoi(Limit.of(20));
        for(Price p : prices){
            if(p.getLow() == 0) continue;
            long margin = p.getHigh() - p.getLow();
            double roi = (double) margin / p.getLow() * 100;
            Flip newFlip = new Flip(p.getItemId(),p.getHigh(),p.getLow(),margin,roi);
            result.add(newFlip);
        }

        return result;
    }
}