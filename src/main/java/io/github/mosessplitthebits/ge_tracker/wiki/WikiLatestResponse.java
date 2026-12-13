package io.github.mosessplitthebits.ge_tracker.wiki;

import java.util.Map;

public record WikiLatestResponse(Map<String,ItemPrice> data) {

    public record ItemPrice(Long high, Long highTime, Long low, Long lowTime) {}
}
