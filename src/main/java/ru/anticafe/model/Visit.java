package ru.anticafe.model;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

public final class Visit {
    private final int tableNumber;
    private final Instant startedAt;
    private final Instant finishedAt;
    private final long billedMinutes;
    private final BigDecimal amount;

    public Visit(int tableNumber, Instant startedAt, Instant finishedAt, long billedMinutes, BigDecimal amount) {
        this.tableNumber = tableNumber;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.billedMinutes = billedMinutes;
        this.amount = amount;
    }

    public int getTableNumber() { return tableNumber; }

    public Duration getDuration() { return Duration.between(startedAt, finishedAt); }

    public long getBilledMinutes() { return billedMinutes; }

    public BigDecimal getAmount() { return amount; }
}
