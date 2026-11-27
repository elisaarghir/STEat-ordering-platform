package fr.pns.teamc.steat.monitoring;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AlertStoreTest {

    private final Alert delayAlert = new Alert(AlertType.MAJOR_DELAY, 20, 15, LocalDateTime.of(2026, 10, 12, 10, 0), "D1");
    private final Alert rateAlert = new Alert(AlertType.FAILURE_RATE, 30.0, 20.0, LocalDateTime.of(2026, 10, 12, 10, 5), "D1");
    private AlertStore store;

    @BeforeEach
    void setUp() {
        store = new AlertStore();
    }

    @Test
    void testNoAlertAtStart() {
        assertEquals(List.of(), store.getAlerts());
    }

    @Test
    void testAlertsAreKeptInOrder() {
        store.notify(delayAlert);
        store.notify(rateAlert);

        assertEquals(List.of(delayAlert, rateAlert), store.getAlerts());
    }

    @Test
    void testReturnedListCannotChangeTheStore() {
        store.notify(delayAlert);

        assertThrows(UnsupportedOperationException.class, () -> store.getAlerts().add(rateAlert));
        assertEquals(List.of(delayAlert), store.getAlerts());
    }

    @Test
    void testClearRemovesAllAlerts() {
        store.notify(delayAlert);
        store.notify(rateAlert);

        store.clear();

        assertEquals(List.of(), store.getAlerts());
    }
}
