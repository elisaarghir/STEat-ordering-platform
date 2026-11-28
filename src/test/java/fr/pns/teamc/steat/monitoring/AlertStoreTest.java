package fr.pns.teamc.steat.monitoring;

import fr.pns.teamc.steat.persistence.JsonFile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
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
    void testAlertsAreKeptAfterARestart(@TempDir Path directory) {
        Path path = directory.resolve("alerts.json");
        new AlertStore(new JsonFile<>(path, Alert[].class)).notify(rateAlert);

        AlertStore restarted = new AlertStore(new JsonFile<>(path, Alert[].class));

        assertEquals(List.of(rateAlert), restarted.getAlerts());
    }

    @Test
    void testClearIsSaved(@TempDir Path directory) {
        Path path = directory.resolve("alerts.json");
        AlertStore saved = new AlertStore(new JsonFile<>(path, Alert[].class));
        saved.notify(delayAlert);
        saved.clear();

        assertEquals(List.of(), new AlertStore(new JsonFile<>(path, Alert[].class)).getAlerts());
    }

    @Test
    void testNoFileYetGivesNoAlert(@TempDir Path directory) {
        AlertStore empty = new AlertStore(new JsonFile<>(directory.resolve("alerts.json"), Alert[].class));

        assertEquals(List.of(), empty.getAlerts());
    }

    @Test
    void testClearRemovesAllAlerts() {
        store.notify(delayAlert);
        store.notify(rateAlert);

        store.clear();

        assertEquals(List.of(), store.getAlerts());
    }
}
