package io.github.mosessplitthebits.ge_tracker;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class PriceFetcher {

    private final WikiClient wiki;
    private final PriceRepository repo;

    public PriceFetcher(WikiClient wiki, PriceRepository repo) {  // Spring injects both
        this.wiki = wiki;
        this.repo = repo;
    }

    public void fetchAndSave() {
        WikiLatestResponse latest = wiki.fetchLatest();
        Instant now = Instant.now();
        List<Price> prices = new ArrayList<>();

        for (Map.Entry<String, WikiLatestResponse.ItemPrice> entry : latest.data().entrySet()) {
            int itemid = Integer.parseInt(entry.getKey());
            WikiLatestResponse.ItemPrice p = entry.getValue();
            Price newPrice = new Price(itemid, p.high(), p.low(), now);
            prices.add(newPrice);

        }

        repo.saveAll(prices);   // one call saves the whole list
        System.out.println("Saved " + prices.size() + " prices");
    }
}
