package ru.anticafe;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.anticafe.model.CafeStatistics;
import ru.anticafe.model.TableSnapshot;
import ru.anticafe.model.Visit;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.Timer;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.OptionalInt;

public final class MainFrame extends JFrame {
    private static final Logger LOGGER = LogManager.getLogger(MainFrame.class);
    private static final String CURRENCY = " руб.";
    private static final String NO_TABLE = "—";
    private final CafeService service;
    private final TableModel tableModel = new TableModel();
    private final JTable table = new JTable(tableModel);
    private final JLabel rateLabel = new JLabel();
    private final JLabel currentTotalLabel = new JLabel();

    public MainFrame(CafeService service) {
        super("Антикафе — учёт времени и оплаты");
        this.service = service;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(850, 500);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(12, 12));
        add(createHeader(), BorderLayout.NORTH);
        add(createTable(), BorderLayout.CENTER);
        add(createActions(), BorderLayout.SOUTH);
        refreshData();
        new Timer(1000, event -> refreshData()).start();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(12, 14, 4, 14));
        JLabel title = new JLabel("Столики антикафе");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        JPanel summary = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 0));
        summary.add(rateLabel);
        summary.add(currentTotalLabel);
        header.add(title, BorderLayout.WEST);
        header.add(summary, BorderLayout.EAST);
        return header;
    }

    private JScrollPane createTable() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(30);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        return new JScrollPane(table);
    }

    private JPanel createActions() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        JButton startButton = new JButton("Посадить гостей");
        JButton finishButton = new JButton("Освободить столик");
        JButton rateButton = new JButton("Изменить тариф");
        JButton archiveButton = new JButton("Архивная статистика");
        startButton.addActionListener(event -> startSelectedVisit());
        finishButton.addActionListener(event -> finishSelectedVisit());
        rateButton.addActionListener(event -> changeRate());
        archiveButton.addActionListener(event -> showArchive());
        actions.add(startButton);
        actions.add(finishButton);
        actions.add(rateButton);
        actions.add(archiveButton);
        return actions;
    }

    private void startSelectedVisit() {
        Integer number = selectedTableNumber();
        if (number == null) {
            return;
        }
        try {
            service.startVisit(number);
            refreshData();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            showError(exception.getMessage());
            LOGGER.warn("Не удалось начать визит", exception);
        }
    }

    private void finishSelectedVisit() {
        Integer number = selectedTableNumber();
        if (number == null) {
            return;
        }
        try {
            Visit visit = service.finishVisit(number);
            refreshData();
            JOptionPane.showMessageDialog(this,
                    "К оплате: " + rubles(visit.getAmount())
                            + "\nОплачено минут: " + visit.getBilledMinutes(),
                    "Визит завершён", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            showError(exception.getMessage());
            LOGGER.warn("Не удалось завершить визит", exception);
        }
    }

    private void changeRate() {
        String input = JOptionPane.showInputDialog(this,
                "Стоимость одной минуты, руб.", service.getPricePerMinute().toPlainString());
        if (input == null) {
            return;
        }
        try {
            BigDecimal rate = new BigDecimal(input.trim().replace(',', '.'));
            service.setPricePerMinute(rate);
            refreshData();
        } catch (IllegalArgumentException exception) {
            showError("Введите положительное число, например 3 или 3,50");
            LOGGER.warn("Введён некорректный тариф: {}", input, exception);
        }
    }

    private void showArchive() {
        CafeStatistics stats = service.getStatistics();
        StringBuilder text = new StringBuilder();
        text.append("Завершённых визитов: ").append(stats.getCompletedVisits()).append('\n');
        text.append("Всего заработано: ").append(rubles(stats.getTotalEarned())).append('\n');
        text.append("Среднее время визита: ").append(formatDuration(stats.getAverageVisitDuration())).append('\n');
        text.append("Чаще выбирали: ").append(tableLabel(stats.getMostSelectedTable())).append('\n');
        text.append("Больше всего принёс: ").append(tableLabel(stats.getHighestRevenueTable())).append('\n');
        appendRecentVisits(text, service.getVisits());
        JOptionPane.showMessageDialog(this, text.toString(),
                "Архивная статистика", JOptionPane.INFORMATION_MESSAGE);
    }

    private void appendRecentVisits(StringBuilder text, List<Visit> visits) {
        if (!visits.isEmpty()) {
            text.append("\nПоследние визиты:\n");
            visits.stream().skip(Math.max(0, visits.size() - 5L)).forEach(visit ->
                    text.append("Столик №").append(visit.getTableNumber())
                            .append(" — ").append(formatDuration(visit.getDuration()))
                            .append(", ").append(rubles(visit.getAmount())).append('\n'));
        }
    }

    private void refreshData() {
        Instant now = Instant.now();
        tableModel.setSnapshots(service.getTableSnapshots(now));
        rateLabel.setText("Тариф: " + rubles(service.getPricePerMinute()) + "/мин");
        currentTotalLabel.setText("Сейчас к оплате: "
                + rubles(service.getCurrentTotal(now)));
    }

    private Integer selectedTableNumber() {
        int row = table.getSelectedRow();
        if (row < 0) {
            showError("Сначала выберите столик в таблице");
            return null;
        }
        return tableModel.getSnapshot(table.convertRowIndexToModel(row)).getTableNumber();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Проверьте действие", JOptionPane.WARNING_MESSAGE);
    }

     
    private String rubles(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString() + CURRENCY;
    }

     
    private String tableLabel(OptionalInt tableNumber) {
        return tableNumber.isPresent() ? "Столик №" + tableNumber.getAsInt() : NO_TABLE;
    }

    private String formatDuration(Duration duration) {
        long seconds = duration.getSeconds();
        return String.format("%02d:%02d:%02d", seconds / 3600,
                (seconds % 3600) / 60, seconds % 60);
    }

    private final class TableModel extends AbstractTableModel {
        private final String[] columns = {"Столик", "Статус", "Время", "Оплачиваемые минуты", "К оплате"};
        private List<TableSnapshot> snapshots = List.of();

        private void setSnapshots(List<TableSnapshot> snapshots) {
            boolean sameRowCount = this.snapshots.size() == snapshots.size();
            this.snapshots = snapshots;
            if (sameRowCount && !snapshots.isEmpty()) {
                fireTableRowsUpdated(0, snapshots.size() - 1);
            } else {
                fireTableDataChanged();
            }
        }

        private TableSnapshot getSnapshot(int row) { return snapshots.get(row); }

        @Override
        public int getRowCount() { return snapshots.size(); }

        @Override
        public int getColumnCount() { return columns.length; }

        @Override
        public String getColumnName(int column) { return columns[column]; }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            TableSnapshot snapshot = snapshots.get(rowIndex);
            switch (columnIndex) {
                case 0: return "№ " + snapshot.getTableNumber();
                case 1: return snapshot.isOccupied() ? "Занят" : "Свободен";
                case 2: return snapshot.isOccupied() ? formatDuration(snapshot.getElapsed()) : "—";
                case 3: return snapshot.isOccupied() ? snapshot.getBilledMinutes() : "—";
                case 4: return snapshot.isOccupied() ? rubles(snapshot.getCurrentCharge()) : "—";
                default: throw new IndexOutOfBoundsException("Нет колонки " + columnIndex);
            }
        }
    }
}
