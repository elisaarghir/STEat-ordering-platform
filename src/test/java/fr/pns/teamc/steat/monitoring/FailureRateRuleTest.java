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
        assertEquals(new Alert(AlertType.FAILURE_RATE, 30.0, 20.0, LocalDateTime.of(2026, 10, 12, 10, 0)), alert);
    }

    @Test
    void testFourFailuresOutOf20GivesNoAlert() {
        assertNull(deliveries(16, 4));
    }

    @Test
    void testFiveFailuresOutOf20GivesAlert() {
        Alert alert = deliveries(15, 5);

        assertNotNull(alert);
        assertEquals(25.0, alert.measuredValue());
        assertEquals(20.0, alert.threshold());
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

    @Test
    void testDefaultConstructor() {
        rule = new FailureRateRule();

        assertNotNull(deliveries(0, 10));
    }
}
