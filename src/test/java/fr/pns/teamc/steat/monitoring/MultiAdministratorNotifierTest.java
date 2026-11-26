package fr.pns.teamc.steat.monitoring;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MultiAdministratorNotifierTest {

    private final Alert alert = new Alert(AlertType.FAILURE_RATE, 30.0, 20.0, LocalDateTime.of(2026, 10, 12, 10, 0), "D1");
    private AdministratorNotifier first;
    private AlertStore store;

    @BeforeEach
    void setUp() {
        first = mock(AdministratorNotifier.class);
        store = new AlertStore();
    }

    @Test
    void testAlertIsSentToEveryNotifier() {
        new MultiAdministratorNotifier(List.of(first, store)).notify(alert);

        verify(first).notify(alert);
        assertEquals(List.of(alert), store.getAlerts());
    }

    @Test
    void testFailingNotifierDoesNotStopTheOthers() {
        doThrow(new IllegalStateException("log is down")).when(first).notify(alert);

        assertDoesNotThrow(() -> new MultiAdministratorNotifier(List.of(first, store)).notify(alert));

        assertEquals(List.of(alert), store.getAlerts());
    }

    @Test
    void testNoNotifier() {
        assertDoesNotThrow(() -> new MultiAdministratorNotifier(List.of()).notify(alert));
    }
}
