package io.github.mosessplitthebits.ge_tracker;

import jakarta.persistence.*;

import java.time.Instant;

@Entity                       // "this class is a table"
@Table(name = "prices")
public class Price {

    @Id                                                  // primary key
    @GeneratedValue(strategy = GenerationType.IDENTITY)  // Postgres auto-numbers it
    private Long id;

    private int itemId;
    private Long high;
    private Long low;
    private Instant fetchedAt;   // when we grabbed this price

    protected Price() {
    }         // JPA needs an empty constructor
    

    public Price(int itemId, Long high, Long low, Instant fetchedAt) {
        this.itemId = itemId;
        this.high = high;
        this.low = low;
        this.fetchedAt = fetchedAt;
    }

    public Long getHigh() {
        return high;
    }

    public Instant getFetchedAt() {
        return fetchedAt;
    }

    public Long getLow() {
        return low;
    }

    public int getItemId() {
        return itemId;
    }
}
