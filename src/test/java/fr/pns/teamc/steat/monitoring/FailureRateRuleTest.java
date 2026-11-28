package fr.pns.teamc.steat.monitoring;

import fr.pns.teamc.steat.delivery.DeliveryEvent;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.DeliveryStatus;
import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FailureRateRuleTest {

    private final DeliveryInfos infos = new DeliveryInfos(LocalTime.of(12, 0), new Location("Nice", "Avenue Valrose", 28), "D1");
    private FailureRateRule rule;

    @BeforeEach
    void setUp() {
        rule = new FailureRateRule(Clock.fixed(Instant.parse("2026-10-12T10:00:00Z"), ZoneOffset.UTC));
    }

    private Alert deliveries(int successes, int failures) {
        Alert last = null;
        for (int i = 0; i < successes; i++) {
            last = rule.evaluate(new DeliveryEvent(infos, LocalTime.of(12, 5), DeliveryStatus.SUCCESS));
        }
        for (int i = 0; i < failures; i++) {
            last = rule.evaluate(new DeliveryEvent(infos, LocalTime.of(12, 5), DeliveryStatus.FAILED));
        }
        return last;
    }

    @Test
    void testLessThan10DeliveriesGivesNoAlert() {
        assertNull(deliveries(0, 9));
    }

    @Test
    void testTenthDeliveryCanGiveAlert() {
        Alert alert = deliveries(0, 10);

        assertNotNull(alert);
        assertEquals(100.0, alert.measuredValue());
    }

    @Test
    void testExactly20PercentOn10DeliveriesGivesNoAlert() {
        assertNull(deliveries(8, 2));
    }

    @Test
    void testMoreThan20PercentOn10DeliveriesGivesAlert() {
        Alert alert = deliveries(7, 3);

        assertNotNull(alert);
        assertEquals(new Alert(AlertType.FAILURE_RATE, 30.0, 20.0, LocalDateTime.of(2026, 10, 12, 10, 0), "D1"), alert);
    }

    @Test
    void testAlertNamesTheDeliveryThatCrossedTheThreshold() {
        deliveries(7, 2);
        DeliveryInfos last = new DeliveryInfos(LocalTime.of(12, 0), new Location("Nice", "Avenue Valrose", 28), "8f14e45f-ceea-467f-a0e6-5e2b1c3d4a7b");

        Alert alert = rule.evaluate(new DeliveryEvent(last, null, DeliveryStatus.FAILED));

        assertEquals("8f14e45f-ceea-467f-a0e6-5e2b1c3d4a7b", alert.deliveryId());
    }

    @Test
    void testFourFailuresOutOf20GivesNoAlert() {
        assertNull(deliveries(16, 4));
    }

    @Test
    void testFiveFailuresOutOf20GivesAlert() {
        assertNull(deliveries(16, 4));

        Alert alert = deliveries(0, 1);

        assertNotNull(alert);
        assertEquals(25.0, alert.measuredValue());
        assertEquals(20.0, alert.threshold());
    }

    @Test
    void testAlertIsGivenOnlyOnceWhileAboveThreshold() {
        assertNotNull(deliveries(7, 3));

        assertNull(deliveries(0, 1));
        assertNull(deliveries(1, 0));
    }

    @Test
    void testNewAlertAfterGoingBackUnderThreshold() {
        assertNotNull(deliveries(7, 3));
        assertNull(deliveries(20, 0));

        assertNotNull(deliveries(0, 5));
    }

    @Test
    void testStatusBeforeAnyDelivery() {
        assertEquals(0, rule.deliveries());
        assertEquals(0, rule.failures());
        assertEquals(0.0, rule.rate());
        assertFalse(rule.isAboveThreshold());
    }

    @Test
    void testStatusAfterDeliveries() {
        deliveries(7, 3);

        assertEquals(10, rule.deliveries());
        assertEquals(3, rule.failures());
        assertEquals(30.0, rule.rate());
        assertTrue(rule.isAboveThreshold());
    }

    @Test
    void testStatusOnlyCountsTheWindow() {
        deliveries(30, 0);

        assertEquals(20, rule.deliveries());
        assertEquals(0, rule.failures());
    }

    @Test
    void testOldDeliveriesLeaveTheWindow() {
        deliveries(0, 1);
        deliveries(15, 4);

        assertNull(deliveries(1, 0));
    }

    @Test
    void testOnlySuccessesGiveNoAlert() {
        assertNull(deliveries(30, 0));
    }

    private List<DeliveryStatus> saved(int successes, int failures) {
        List<DeliveryStatus> statuses = new ArrayList<>();
        for (int i = 0; i < successes; i++) {
            statuses.add(DeliveryStatus.SUCCESS);
        }
        for (int i = 0; i < failures; i++) {
            statuses.add(DeliveryStatus.FAILED);
        }
        return statuses;
    }

    @Test
    void testRestoreKeepsTheSavedDeliveries() {
        rule.restore(saved(7, 2));

        assertEquals(9, rule.deliveries());
        assertEquals(2, rule.failures());
        assertFalse(rule.isAboveThreshold());
    }

    @Test
    void testRestoredDeliveriesCountForTheNextAlert() {
        rule.restore(saved(7, 2));

        assertNotNull(deliveries(0, 1));
    }

    @Test
    void testRestoreKeepsOnlyTheWindow() {
        rule.restore(saved(0, 10));
        rule.restore(saved(25, 0));

        assertEquals(20, rule.deliveries());
        assertEquals(0, rule.failures());
    }

    @Test
    void testNoSecondAlertAfterRestoreAboveThreshold() {
        rule.restore(saved(7, 3));

        assertTrue(rule.isAboveThreshold());
        assertNull(deliveries(0, 1));
    }

    @Test
    void testRestoreReplacesThePreviousHistory() {
        deliveries(0, 5);

        rule.restore(saved(2, 0));

        assertEquals(2, rule.deliveries());
        assertEquals(0, rule.failures());
    }

    @Test
    void testDefaultConstructor() {
        rule = new FailureRateRule();

        assertNotNull(deliveries(0, 10));
    }
}
