package ru.anticafe;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.math.BigDecimal;

public final class Main {
    private static final Logger LOGGER = LogManager.getLogger(Main.class);

    private Main() { }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception exception) {
            LOGGER.warn("Не удалось включить системное оформление окна", exception);
        }
        SwingUtilities.invokeLater(() -> {
            CafeService service = new CafeService(10, new BigDecimal("3.00"));
            new MainFrame(service).setVisible(true);
            LOGGER.info("Приложение учёта антикафе запущено");
        });
    }
}
