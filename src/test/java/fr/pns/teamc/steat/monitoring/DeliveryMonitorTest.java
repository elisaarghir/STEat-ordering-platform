package fr.pns.teamc.steat.monitoring;

import fr.pns.teamc.steat.delivery.DeliveryEvent;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.DeliveryStatus;
import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.mockito.Mockito.*;

class DeliveryMonitorTest {

    private final DeliveryInfos infos = new DeliveryInfos(LocalTime.of(12, 0), new Location("Nice", "Avenue Valrose", 28), "D1");
    private final Alert delayAlert = new Alert(AlertType.MAJOR_DELAY, 20, 15, LocalDateTime.of(2026, 10, 12, 10, 0), "D1");
    private final Alert rateAlert = new Alert(AlertType.FAILURE_RATE, 25.0, 20.0, LocalDateTime.of(2026, 10, 12, 10, 0), "D1");
    private AlertRule firstRule;
    private AlertRule secondRule;
    private AdministratorNotifier notifier;
    private DeliveryMonitor monitor;

    @BeforeEach
    void setUp() {
        firstRule = mock(AlertRule.class);
        secondRule = mock(AlertRule.class);
        notifier = mock(AdministratorNotifier.class);
        monitor = new DeliveryMonitor(List.of(firstRule, secondRule), notifier);
    }

    @Test
    void testSuccessIsCheckedByAllRules() {
        DeliveryEvent event = new DeliveryEvent(infos, LocalTime.of(12, 5), DeliveryStatus.SUCCESS);

        monitor.onDeliveryUpdate(event);

        verify(firstRule).evaluate(event);
        verify(secondRule).evaluate(event);
    }

    @Test
    void testFailureIsCheckedByAllRules() {
        DeliveryEvent event = new DeliveryEvent(infos, LocalTime.of(12, 5), DeliveryStatus.FAILED);

        monitor.onDeliveryFailure(event);

        verify(firstRule).evaluate(event);
        verify(secondRule).evaluate(event);
    }

    @Test
    void testInProgressIsIgnored() {
        monitor.onDeliveryUpdate(new DeliveryEvent(infos, null, DeliveryStatus.IN_PROGRESS));

        verifyNoInteractions(firstRule, secondRule, notifier);
    }

    @Test
    void testPendingIsIgnored() {
        monitor.onDeliveryUpdate(new DeliveryEvent(infos, null, DeliveryStatus.PENDING));

        verifyNoInteractions(firstRule, secondRule, notifier);
    }

    @Test
    void testNoAlertMeansNoNotification() {
        monitor.onDeliveryUpdate(new DeliveryEvent(infos, LocalTime.of(12, 5), DeliveryStatus.SUCCESS));

        verifyNoInteractions(notifier);
    }

    @Test
    void testAlertIsSentToNotifier() {
        DeliveryEvent event = new DeliveryEvent(infos, LocalTime.of(12, 20), DeliveryStatus.SUCCESS);
        when(firstRule.evaluate(event)).thenReturn(delayAlert);

        monitor.onDeliveryUpdate(event);

        verify(notifier).notify(delayAlert);
        verifyNoMoreInteractions(notifier);
    }

    @Test
    void testEachRuleCanSendItsOwnAlert() {
        DeliveryEvent event = new DeliveryEvent(infos, LocalTime.of(12, 20), DeliveryStatus.FAILED);
        when(firstRule.evaluate(event)).thenReturn(delayAlert);
        when(secondRule.evaluate(event)).thenReturn(rateAlert);

        monitor.onDeliveryFailure(event);

        verify(notifier).notify(delayAlert);
        verify(notifier).notify(rateAlert);
    }
}
