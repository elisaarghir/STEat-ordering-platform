package fr.pns.teamc.steat.app;

import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.DeliveryStatus;
import fr.pns.teamc.steat.delivery.ps7.HttpDeliveryService;
import fr.pns.teamc.steat.delivery.ps7.Ps7Client;
import fr.pns.teamc.steat.monitoring.FailureRateRule;
import fr.pns.teamc.steat.order.OrderInfos;
import fr.pns.teamc.steat.order.OrderSaver;
import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class ResumeDeliveriesTest {

    private final Location campus = new Location("Lyon", "Rue de l'Oratoire", 0);

    private OrderInfos order(String deliveryId, DeliveryStatus status) {
        return new OrderInfos(new DeliveryInfos(LocalTime.of(12, 30), campus, deliveryId), List.of(), null, null, status);
    }

    @Test
    void testOnlyUnfinishedPs7DeliveriesAreFollowedAgain() {
        OrderSaver orders = new OrderSaver();
        orders.restore(List.of(
                order("8f14e45f-ceea-467f-a0e6-5e2b1c3d4a7b", DeliveryStatus.IN_PROGRESS),
                order("6b1c7e2a-4d5f-4a8b-9c0d-1e2f3a4b5c6d", DeliveryStatus.PENDING),
                order("0a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d", DeliveryStatus.SUCCESS),
                order("1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d", DeliveryStatus.FAILED),
                order("D1", DeliveryStatus.IN_PROGRESS)));
        HttpDeliveryService ps7 = new HttpDeliveryService(mock(Ps7Client.class));

        assertEquals(2, App.resumeDeliveries(ps7, orders));
    }

    @Test
    void testFailureRateIsRestoredFromFinishedDeliveries() {
        OrderSaver orders = new OrderSaver();
        orders.restore(List.of(
                order("0a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d", DeliveryStatus.SUCCESS),
                order("1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d", DeliveryStatus.FAILED),
                order("8f14e45f-ceea-467f-a0e6-5e2b1c3d4a7b", DeliveryStatus.IN_PROGRESS),
                order("6b1c7e2a-4d5f-4a8b-9c0d-1e2f3a4b5c6d", DeliveryStatus.PENDING)));
        FailureRateRule rule = new FailureRateRule();

        assertEquals(2, App.restoreFailureRate(rule, orders));
        assertEquals(1, rule.failures());
    }

    @Test
    void testNothingToFollowAgain() {
        HttpDeliveryService ps7 = new HttpDeliveryService(mock(Ps7Client.class));

        assertEquals(0, App.resumeDeliveries(ps7, new OrderSaver()));
    }
}
