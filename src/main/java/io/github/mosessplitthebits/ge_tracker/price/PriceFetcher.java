package io.github.mosessplitthebits.ge_tracker.price;

import io.github.mosessplitthebits.ge_tracker.wiki.WikiClient;
import io.github.mosessplitthebits.ge_tracker.wiki.WikiHourResponse;
import io.github.mosessplitthebits.ge_tracker.wiki.WikiLatestResponse;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class PriceFetcher {

    private final WikiClient wiki;
    private final PriceRepository repo;
    private final Counter pricesSaved;

    public PriceFetcher(WikiClient wiki, PriceRepository repo, MeterRegistry registry) {  // Spring injects both
        this.wiki = wiki;
        this.repo = repo;
        this.pricesSaved = Counter.builder("getracker.prices.saved")
                .description("Prices saved from the Wiki API")
                .register(registry);
    }

    @Scheduled(fixedRate = 300_000)   // every 5 minutes, in milliseconds
    public void fetchAndSave() {
        WikiLatestResponse latest = wiki.fetchLatest();
        WikiHourResponse hour = wiki.fetchHour();
        Instant now = Instant.now();
        List<Price> prices = new ArrayList<>();

        for (Map.Entry<String, WikiLatestResponse.ItemPrice> entry : latest.data().entrySet()) {
            int itemid = Integer.parseInt(entry.getKey());
            WikiLatestResponse.ItemPrice p = entry.getValue();
            WikiHourResponse.ItemHour h = hour.data().get(entry.getKey());
            long highVol = 0;
            long lowVol = 0;
            if(h != null){
                if(h.highPriceVolume() != null) highVol = h.highPriceVolume();
                if(h.lowPriceVolume() != null) lowVol = h.lowPriceVolume();
            }
            prices.add(new Price(itemid, p.high(), highVol, p.low(), lowVol, now));
        }

        repo.saveAll(prices);   // one call saves the whole list
        pricesSaved.increment(prices.size());
        System.out.println("Saved " + prices.size() + " prices");
    }
}
