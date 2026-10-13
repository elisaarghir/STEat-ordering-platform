package fr.pns.teamc.steat.monitoring;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.delivery.BadDeliveryEvent;
import fr.pns.teamc.steat.delivery.DeliveryFailureStatus;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.monitoring.delivery.BadDeliveryMonitor;
import fr.pns.teamc.steat.monitoring.delivery.ClientRelatedStrategy;
import fr.pns.teamc.steat.monitoring.delivery.DeliveryCancelledByStaffStrategy;
import fr.pns.teamc.steat.monitoring.delivery.DeliveryPointUnreachableStrategy;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.payment.ExternalPaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.Mockito.mockConstruction;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class BadDeliveryMonitorTest {

    private App appMock;

    private BadDeliveryEvent eventMock;

    private BadDeliveryMonitor badDeliveryMonitor;
    private ExternalPaymentService paymentService;

    @BeforeEach
    void setUp() {
        appMock = Mockito.mock(App.class);

        paymentService = new ExternalPaymentService();
        when(appMock.getPaymentService()).thenReturn(paymentService);
        badDeliveryMonitor = new BadDeliveryMonitor(appMock);
        eventMock = Mockito.mock(BadDeliveryEvent.class);
    }

    @Test
    void testOnBadDelivery_ClientNotFound() {
        when(eventMock.failureStatus()).thenReturn(DeliveryFailureStatus.CLIENT_NOT_FOUND);

        assertDoesNotThrow(() -> badDeliveryMonitor.onBadDelivery(eventMock));
    }

    @Test
    void testOnBadDelivery_CancelledByUser() {
        when(eventMock.failureStatus()).thenReturn(DeliveryFailureStatus.CANCELLED_BY_USER);

        assertDoesNotThrow(() -> badDeliveryMonitor.onBadDelivery(eventMock));
    }

    @Test
    void testOnBadDelivery_CancelledByStaff() {
        when(eventMock.failureStatus()).thenReturn(DeliveryFailureStatus.CANCELLED_BY_STAFF);

        assertDoesNotThrow(() -> badDeliveryMonitor.onBadDelivery(eventMock));
    }

    @Test
    void testOnBadDelivery_DeliveryPointUnreachable() {
        when(eventMock.failureStatus()).thenReturn(DeliveryFailureStatus.DELIVERY_POINT_UNREACHABLE);

        assertDoesNotThrow(() -> badDeliveryMonitor.onBadDelivery(eventMock));
    }

    @Test
    void testClientNotFoundInstantiatesClientRelatedStrategy() {
        when(eventMock.failureStatus()).thenReturn(DeliveryFailureStatus.CLIENT_NOT_FOUND);

        try (MockedConstruction<ClientRelatedStrategy> mocked = mockConstruction(ClientRelatedStrategy.class)) {
            badDeliveryMonitor.onBadDelivery(eventMock);

            assertEquals(1, mocked.constructed().size());
            ClientRelatedStrategy strategyInstance = mocked.constructed().get(0);
            verify(strategyInstance).apply(appMock);
        }
    }

    @Test
    void testCancelledByUserInstantiatesClientRelatedStrategy() {
        when(eventMock.failureStatus()).thenReturn(DeliveryFailureStatus.CANCELLED_BY_USER);

        try (MockedConstruction<ClientRelatedStrategy> mocked = mockConstruction(ClientRelatedStrategy.class)) {
            badDeliveryMonitor.onBadDelivery(eventMock);

            assertEquals(1, mocked.constructed().size());
            ClientRelatedStrategy strategyInstance = mocked.constructed().get(0);
            verify(strategyInstance).apply(appMock);
        }
    }

    @Test
    void testCancelledByStaffInstantiatesDeliveryCancelledByStaffStrategy() {
        when(eventMock.failureStatus()).thenReturn(DeliveryFailureStatus.CANCELLED_BY_STAFF);

        try (MockedConstruction<DeliveryCancelledByStaffStrategy> mocked = mockConstruction(DeliveryCancelledByStaffStrategy.class)) {
            badDeliveryMonitor.onBadDelivery(eventMock);

            assertEquals(1, mocked.constructed().size());
            DeliveryCancelledByStaffStrategy strategyInstance = mocked.constructed().get(0);
            verify(strategyInstance).apply(appMock);
        }
    }

    @Test
    void testDeliveryPointUnreachableInstantiatesDeliveryPointUnreachableStrategy() {
        when(eventMock.failureStatus()).thenReturn(DeliveryFailureStatus.DELIVERY_POINT_UNREACHABLE);

        try (MockedConstruction<DeliveryPointUnreachableStrategy> mocked = mockConstruction(DeliveryPointUnreachableStrategy.class)) {
            badDeliveryMonitor.onBadDelivery(eventMock);

            assertEquals(1, mocked.constructed().size());
            DeliveryPointUnreachableStrategy strategyInstance = mocked.constructed().get(0);
            verify(strategyInstance).apply(appMock);
        }
    }
}