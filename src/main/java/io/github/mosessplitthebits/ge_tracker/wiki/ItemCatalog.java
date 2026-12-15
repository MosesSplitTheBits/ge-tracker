package io.github.mosessplitthebits.ge_tracker.wiki;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ItemCatalog {

    private final WikiClient wikiClient;
    private volatile Map<Integer, WikiItem> items = Map.of();

    public ItemCatalog(WikiClient wikiClient) {
        this.wikiClient = wikiClient;
    }

    @Scheduled(fixedRate = 86_400_000) // runs at startup, then daily
    public void refresh() {
        List<WikiItem> itemsList = wikiClient.fetchMapping();
        Map<Integer, WikiItem> fresh = new HashMap<>();
        for(WikiItem item : itemsList){
            int itemId = item.id();
            fresh.put(itemId, item);
        }
        //Makes map readonly for safety.
        items = Map.copyOf(fresh);
        System.out.println("Loaded " + items.size() + " item names");
    }

    public String nameOf(int itemId) {
        WikiItem item = items.get(itemId);
        if(item == null) return "Unknown item " + itemId;
        return item.name();
    }

    public Integer limitOf(int itemId) {
        WikiItem item = items.get(itemId);
        if(item == null) return null;
        return item.limit();
    }
}
