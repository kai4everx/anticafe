package ru.anticafe.model;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.OptionalInt;

public final class CafeStatistics {
    private final int completedVisits;
    private final BigDecimal totalEarned;
    private final Duration averageVisitDuration;
    private final OptionalInt mostSelectedTable;
    private final OptionalInt highestRevenueTable;

    public CafeStatistics(int completedVisits, BigDecimal totalEarned, Duration averageVisitDuration,
                          OptionalInt mostSelectedTable, OptionalInt highestRevenueTable) {
        this.completedVisits = completedVisits;
        this.totalEarned = totalEarned;
        this.averageVisitDuration = averageVisitDuration;
        this.mostSelectedTable = mostSelectedTable;
        this.highestRevenueTable = highestRevenueTable;
    }

    public int getCompletedVisits() { return completedVisits; }

    public BigDecimal getTotalEarned() { return totalEarned; }

    public Duration getAverageVisitDuration() { return averageVisitDuration; }

    public OptionalInt getMostSelectedTable() { return mostSelectedTable; }

    public OptionalInt getHighestRevenueTable() { return highestRevenueTable; }
}
