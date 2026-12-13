package io.github.mosessplitthebits.ge_tracker.mover;

public record Mover(int itemId, String name, long oldHigh, long newHigh, double changePercent) {}
