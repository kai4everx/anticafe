package ru.anticafe.model;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

 



public final class TableSession {
    private final int tableNumber;
    private final Instant startedAt;
    private final BigDecimal pricePerMinute;

    public TableSession(int tableNumber, Instant startedAt, BigDecimal pricePerMinute) {
        this.tableNumber = tableNumber;
        this.startedAt = startedAt;
        this.pricePerMinute = pricePerMinute;
    }

    public int getTableNumber() {
        return tableNumber;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public BigDecimal getPricePerMinute() {
        return pricePerMinute;
    }

    public Duration elapsedAt(Instant now) {
        return Duration.between(startedAt, now);
    }
}
