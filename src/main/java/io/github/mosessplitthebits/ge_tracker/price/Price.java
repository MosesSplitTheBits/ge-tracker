package io.github.mosessplitthebits.ge_tracker.price;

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
    private Long highVolume;
    private Long lowVolume;
    private Instant fetchedAt;   // when we grabbed this price

    protected Price() {
    }         // JPA needs an empty constructor
    

    public Price(int itemId, Long high, Long highVolume, Long low, Long lowVolume, Instant fetchedAt) {
        this.itemId = itemId;
        this.high = high;
        this.low = low;
        this.highVolume = highVolume;
        this.lowVolume = lowVolume;
        this.fetchedAt = fetchedAt;
    }

    public Long getLowVolume() {
        return lowVolume;
    }

    public void setLowVolume(Long lowVolume) {
        this.lowVolume = lowVolume;
    }

    public Long getHighVolume() {
        return highVolume;
    }

    public void setHighVolume(Long highVolume) {
        this.highVolume = highVolume;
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
