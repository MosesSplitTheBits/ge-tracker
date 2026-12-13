package io.github.mosessplitthebits.ge_tracker.wiki;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ItemCatalog {

    private final WikiClient wikiClient;
    private volatile Map<Integer, String> names = Map.of();

    public ItemCatalog(WikiClient wikiClient) {
        this.wikiClient = wikiClient;
    }

    @Scheduled(fixedRate = 86_400_000) // runs at startup, then daily
    public void refresh() {
        List<WikiItem> items = wikiClient.fetchMapping();
        Map<Integer, String> fresh = new HashMap<>();
        for(WikiItem item : items){
            int itemId = item.id();
            String name = item.name();
            fresh.put(itemId, name);
        }
        //Makes map readonly for safety.
        names = Map.copyOf(fresh);
        System.out.println("Loaded " + names.size() + " item names");
    }

    public String nameOf(int itemId) {
        return names.getOrDefault(itemId, "Unknown item " + itemId);
    }
}
