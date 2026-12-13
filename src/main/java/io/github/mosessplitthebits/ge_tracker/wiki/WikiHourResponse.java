package io.github.mosessplitthebits.ge_tracker.wiki;

import java.util.Map;

public record WikiHourResponse(Map<String,ItemHour> data) {

    public record ItemHour(Long avgHighPrice, Long highPriceVolume, Long avgLowPrice, Long lowPriceVolume) {

    }
}