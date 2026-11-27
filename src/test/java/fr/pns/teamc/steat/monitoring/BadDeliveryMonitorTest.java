package fr.pns.teamc.steat.monitoring;

import fr.pns.teamc.steat.delivery.BadDeliveryEvent;
import fr.pns.teamc.steat.delivery.DeliveryFailureStatus;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.monitoring.delivery.BadDeliveryMonitor;
import fr.pns.teamc.steat.monitoring.delivery.ResolutionStatus;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.payment.PaymentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalTime;

import static fr.pns.teamc.steat.delivery.DeliveryFailureStatus.*;
import static fr.pns.teamc.steat.monitoring.delivery.ResolutionStatus.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BadDeliveryMonitorTest {
    private static final String DELIVERY_ID = "delivery-1";

    private final PaymentService paymentService = mock(PaymentService.class);
    private final BadDeliveryMonitor monitor = new BadDeliveryMonitor(paymentService);

    @Test
    void closesWithoutRefundWhenTheStudentIsAbsent() {
        report(DELIVERY_ID, CLIENT_NOT_FOUND);

        assertStatus(DELIVERY_ID, CLOSED_NO_REFUND);
        assertFalse(monitor.requestRefund(DELIVERY_ID));
        verifyNoInteractions(paymentService);
    }

    @ParameterizedTest
    @EnumSource(value = DeliveryFailureStatus.class,
            names = {"DELIVERY_POINT_UNREACHABLE", "CANCELLED_BY_USER", "CANCELLED_BY_STAFF"})
    void refundsTheOtherThreeCausesAutomatically(DeliveryFailureStatus cause) {
        when(paymentService.askForRefund()).thenReturn(true);

        report(DELIVERY_ID, cause);

        assertStatus(DELIVERY_ID, CANCELLED_REFUNDED);
        assertFalse(monitor.requestRefund(DELIVERY_ID));
        verify(paymentService).askForRefund();
    }

    @Test
    void keepsTheFirstResolutionSeparatelyForEachDelivery() {
        when(paymentService.askForRefund()).thenReturn(true);

        report(DELIVERY_ID, CANCELLED_BY_USER);
        report(DELIVERY_ID, DELIVERY_POINT_UNREACHABLE);
        report("delivery-2", CLIENT_NOT_FOUND);
        report("delivery-2", CANCELLED_BY_STAFF);

        assertStatus(DELIVERY_ID, CANCELLED_REFUNDED);
        assertStatus("delivery-2", CLOSED_NO_REFUND);
        verify(paymentService).askForRefund();
    }

    @Test
    void retriesOnlyWhenTheStudentRequestsItAfterARefundFailure() {
        when(paymentService.askForRefund()).thenReturn(false, false, true);

        report(DELIVERY_ID, DELIVERY_POINT_UNREACHABLE);
        report(DELIVERY_ID, CANCELLED_BY_USER);
        assertStatus(DELIVERY_ID, REFUND_FAILED);
        verify(paymentService).askForRefund();

        assertFalse(monitor.requestRefund(DELIVERY_ID));
        assertStatus(DELIVERY_ID, REFUND_FAILED);
        assertTrue(monitor.requestRefund(DELIVERY_ID));
        assertStatus(DELIVERY_ID, CANCELLED_REFUNDED);
        assertFalse(monitor.requestRefund(DELIVERY_ID));
        verify(paymentService, times(3)).askForRefund();
    }

    @Test
    void declinesARefundWithoutARecordedIncident() {
        assertFalse(monitor.requestRefund(DELIVERY_ID));
        assertTrue(monitor.getStatus(DELIVERY_ID).isEmpty());
        verifyNoInteractions(paymentService);
    }

    private void report(String deliveryId, DeliveryFailureStatus cause) {
        var location = new Location("Caluire-et-Cuire", "Rue de l'Oratoire", 0);
        var delivery = new DeliveryInfos(LocalTime.NOON, location, deliveryId);
        monitor.onBadDelivery(new BadDeliveryEvent(delivery, cause));
    }

    private void assertStatus(String deliveryId, ResolutionStatus expected) {
        assertEquals(expected, monitor.getStatus(deliveryId).orElseThrow());
    }
}
