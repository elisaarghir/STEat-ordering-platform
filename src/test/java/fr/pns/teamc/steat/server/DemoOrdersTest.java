package fr.pns.teamc.steat.server;

import fr.pns.teamc.steat.delivery.DeliveryStatus;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

class DemoOrdersTest {
    private final Instant now = Instant.parse("2026-11-25T23:59:50Z");

    @Test void everyInitialStateIsPresentAndHasAbsoluteDates() {
        for (var status : DeliveryStatus.values()) {
            var timing = DemoOrders.timing(status, 900, 1200, now);
            assertEquals(status, timing.statusAt(now));
            assertTrue(timing.preparationStartedAt().isAfter(timing.sentAt()));
            assertTrue(timing.estimatedArrivalAt().isAfter(timing.deliveryStartedAt()));
        }
    }

    @Test void transitionsCrossMidnightAndFailureRemainsTerminal() {
        var timing = DemoOrders.timing(DeliveryStatus.PENDING, 900, 1200, now);
        assertEquals(DeliveryStatus.PREPARING, timing.statusAt(timing.preparationStartedAt()));
        assertEquals(DeliveryStatus.IN_PROGRESS, timing.statusAt(timing.deliveryStartedAt()));
        assertEquals(DeliveryStatus.SUCCESS, timing.statusAt(timing.estimatedArrivalAt()));
        assertEquals("2026-11-26T00:00:50Z", timing.preparationStartedAt().toString());
        var failed = DemoOrders.timing(DeliveryStatus.FAILED, 900, 1200, now);
        assertEquals(DeliveryStatus.FAILED, failed.statusAt(now.plusSeconds(86400)));
    }
}
