package ru.anticafe.model;

import java.math.BigDecimal;
import java.time.Duration;

public final class TableSnapshot {
    private final int tableNumber;
    private final boolean occupied;
    private final Duration elapsed;
    private final long billedMinutes;
    private final BigDecimal currentCharge;

    public TableSnapshot(int tableNumber, boolean occupied, Duration elapsed, long billedMinutes,
                         BigDecimal currentCharge) {
        this.tableNumber = tableNumber;
        this.occupied = occupied;
        this.elapsed = elapsed;
        this.billedMinutes = billedMinutes;
        this.currentCharge = currentCharge;
    }

    public int getTableNumber() { return tableNumber; }

    public boolean isOccupied() { return occupied; }

    public Duration getElapsed() { return elapsed; }

    public long getBilledMinutes() { return billedMinutes; }

    public BigDecimal getCurrentCharge() { return currentCharge; }
}
