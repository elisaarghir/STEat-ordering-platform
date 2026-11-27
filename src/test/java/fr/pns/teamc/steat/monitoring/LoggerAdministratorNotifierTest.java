package fr.pns.teamc.steat.monitoring;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class LoggerAdministratorNotifierTest {

    private final Logger logger = Logger.getLogger(LoggerAdministratorNotifier.class.getName());
    private final List<LogRecord> records = new ArrayList<>();
    private final Handler handler = new Handler() {
        public void publish(LogRecord logRecord) {
            records.add(logRecord);
        }

        public void flush() {
        }

        public void close() {
        }
    };

    @BeforeEach
    void setUp() {
        logger.addHandler(handler);
    }

    @AfterEach
    void tearDown() {
        logger.removeHandler(handler);
    }

    @Test
    void testAlertIsLoggedAsWarning() {
        Alert alert = new Alert(AlertType.FAILURE_RATE, 25.0, 20.0, LocalDateTime.of(2026, 10, 12, 10, 0), "D1");

        new LoggerAdministratorNotifier().notify(alert);

        assertEquals(1, records.size());
        assertEquals(Level.WARNING, records.get(0).getLevel());
    }

    @Test
    void testLogContainsAllAlertDetails() {
        LocalDateTime timestamp = LocalDateTime.of(2026, 10, 12, 10, 0);
        Alert alert = new Alert(AlertType.MAJOR_DELAY, 20, 15, timestamp, "D1");

        new LoggerAdministratorNotifier().notify(alert);

        assertEquals("Alert MAJOR_DELAY on delivery D1: measured value 20.0, threshold 15.0, at 2026-10-12T10:00",
                records.get(0).getMessage());
    }
}
