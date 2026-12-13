package io.github.mosessplitthebits.ge_tracker.wiki;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component   // Spring creates one instance and can inject it anywhere
public class WikiClient {

    private final RestClient restClient = RestClient.builder()
            .baseUrl("https://prices.runescape.wiki/api/v1/osrs")
            .defaultHeader("User-Agent", "ge-tracker learning project")
            .build();

    public WikiLatestResponse fetchLatest() {
        return restClient.get()
                .uri("/latest")
                .retrieve()                        // send it, throw if the status is an error
                .body(WikiLatestResponse.class);   // JSON → your record
    }

    public WikiHourResponse fetchHour(){
        return restClient.get()
                .uri("/1h")
                .retrieve()
                .body(WikiHourResponse.class);
    }

    public List<WikiItem> fetchMapping() {
        return restClient.get()
                .uri("/mapping")
                .retrieve()
                .body(new ParameterizedTypeReference<List<WikiItem>>() {});
    }
}
