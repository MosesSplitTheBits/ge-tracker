package io.github.mosessplitthebits.ge_tracker.flip;

public record Flip(int itemId, String name, long high, long low, long margin, double roiPercent, Integer buyLimit, Long profitPer4h) {
}
