package ru.anticafe;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.anticafe.model.CafeStatistics;
import ru.anticafe.model.TableSession;
import ru.anticafe.model.TableSnapshot;
import ru.anticafe.model.Visit;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

public final class CafeService {
    private static final Logger LOGGER = LogManager.getLogger(CafeService.class);
    private final int tableCount;
    private final Map<Integer, TableSession> activeSessions = new HashMap<>();
    private final List<Visit> visits = new ArrayList<>();
    private BigDecimal pricePerMinute;

    public CafeService(int tableCount, BigDecimal pricePerMinute) {
        if (tableCount < 1) {
            throw new IllegalArgumentException("Количество столиков должно быть больше нуля");
        }
        this.tableCount = tableCount;
        setPricePerMinute(pricePerMinute);
    }

    public void startVisit(int tableNumber) {
        checkTableNumber(tableNumber);
        if (activeSessions.containsKey(tableNumber)) {
            throw new IllegalStateException("Столик " + tableNumber + " уже занят");
        }
        activeSessions.put(tableNumber, new TableSession(tableNumber, Instant.now(), pricePerMinute));
        LOGGER.info("Начат визит за столиком {}", tableNumber);
    }

    public Visit finishVisit(int tableNumber) {
        checkTableNumber(tableNumber);
        TableSession session = activeSessions.get(tableNumber);
        if (session == null) {
            throw new IllegalStateException("Столик " + tableNumber + " свободен");
        }
        Instant finishedAt = Instant.now();
        long minutes = billedMinutes(session.elapsedAt(finishedAt));
        BigDecimal amount = chargeFor(session, minutes);
        Visit visit = new Visit(tableNumber, session.getStartedAt(), finishedAt, minutes, amount);
        visits.add(visit);
        activeSessions.remove(tableNumber);
        LOGGER.info("Визит за столиком {} завершён: {} мин., {} руб.", tableNumber, minutes, amount);
        return visit;
    }

    public List<TableSnapshot> getTableSnapshots(Instant now) {
        List<TableSnapshot> snapshots = new ArrayList<>();
        for (int number = 1; number <= tableCount; number++) {
            TableSession session = activeSessions.get(number);
            if (session == null) {
                snapshots.add(new TableSnapshot(number, false, Duration.ZERO, 0,
                        BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)));
            } else {
                Duration elapsed = session.elapsedAt(now);
                long minutes = billedMinutes(elapsed);
                snapshots.add(new TableSnapshot(number, true, elapsed, minutes, chargeFor(session, minutes)));
            }
        }
        return Collections.unmodifiableList(snapshots);
    }

    public BigDecimal getCurrentTotal(Instant now) {
        return getTableSnapshots(now).stream().filter(TableSnapshot::isOccupied)
                .map(TableSnapshot::getCurrentCharge).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getPricePerMinute() { return pricePerMinute; }

    public void setPricePerMinute(BigDecimal pricePerMinute) {
        if (pricePerMinute == null || pricePerMinute.signum() <= 0) {
            throw new IllegalArgumentException("Тариф должен быть больше нуля");
        }
        this.pricePerMinute = pricePerMinute.setScale(2, RoundingMode.HALF_UP);
        LOGGER.info("Установлен тариф {} руб./мин.", this.pricePerMinute);
    }

    public CafeStatistics getStatistics() {
        BigDecimal earned = visits.stream().map(Visit::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long totalSeconds = visits.stream().mapToLong(visit -> visit.getDuration().getSeconds()).sum();
        Duration average = visits.isEmpty() ? Duration.ZERO
                : Duration.ofSeconds(totalSeconds / visits.size());
        Map<Integer, Integer> selections = new HashMap<>();
        Map<Integer, BigDecimal> revenue = new HashMap<>();
        visits.forEach(visit -> {
            selections.merge(visit.getTableNumber(), 1, Integer::sum);
            revenue.merge(visit.getTableNumber(), visit.getAmount(), BigDecimal::add);
        });
        return new CafeStatistics(visits.size(), earned, average,
                findTopTable(selections), findTopTable(revenue));
    }

    public List<Visit> getVisits() {
        return Collections.unmodifiableList(new ArrayList<>(visits));
    }

    public int getTableCount() { return tableCount; }

    private long billedMinutes(Duration duration) {
        long fullMinutes = duration.toMinutes();
        return Math.max(1, fullMinutes + (duration.minusMinutes(fullMinutes).isZero() ? 0 : 1));
    }

    private void checkTableNumber(int tableNumber) {
        if (tableNumber < 1 || tableNumber > tableCount) {
            throw new IllegalArgumentException("Номер столика должен быть от 1 до " + tableCount);
        }
    }

     
    private BigDecimal chargeFor(TableSession session, long minutes) {
        return session.getPricePerMinute().multiply(BigDecimal.valueOf(minutes));
    }

     



    private <V extends Comparable<V>> OptionalInt findTopTable(Map<Integer, V> valueByTable) {
        Comparator<Map.Entry<Integer, V>> byValueDescending =
                (first, second) -> second.getValue().compareTo(first.getValue());
        return valueByTable.entrySet().stream()
                .min(byValueDescending.thenComparing(Map.Entry.comparingByKey()))
                .map(entry -> OptionalInt.of(entry.getKey()))
                .orElse(OptionalInt.empty());
    }
}
