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

class DelayRuleTest {

    private final DeliveryInfos infos = new DeliveryInfos(LocalTime.of(12, 0), new Location("Nice", "Avenue Valrose", 28), "D1");
    private DelayRule rule;

    @BeforeEach
    void setUp() {
        rule = new DelayRule(Clock.fixed(Instant.parse("2026-10-12T10:00:00Z"), ZoneOffset.UTC));
    }

    private Alert evaluateArrival(LocalTime arrival) {
        return rule.evaluate(new DeliveryEvent(infos, arrival, DeliveryStatus.SUCCESS));
    }

    @Test
    void testOnTimeDeliveryGivesNoAlert() {
        assertNull(evaluateArrival(LocalTime.of(12, 0)));
    }

    @Test
    void testEarlyDeliveryGivesNoAlert() {
        assertNull(evaluateArrival(LocalTime.of(11, 50)));
    }

    @Test
    void testDelayOfExactly15MinutesGivesNoAlert() {
        assertNull(evaluateArrival(LocalTime.of(12, 15)));
    }

    @Test
    void testDelayOf16MinutesGivesAlert() {
        Alert alert = evaluateArrival(LocalTime.of(12, 16));

        assertNotNull(alert);
        assertEquals(new Alert(AlertType.MAJOR_DELAY, 16, 15, LocalDateTime.of(2026, 10, 12, 10, 0), "D1"), alert);
    }

    @Test
    void testFailedDeliveryWithMajorDelayGivesAlert() {
        Alert alert = rule.evaluate(new DeliveryEvent(infos, LocalTime.of(12, 30), DeliveryStatus.FAILED));

        assertNotNull(alert);
        assertEquals(30, alert.measuredValue());
    }

    @Test
    void testDeliveryWithoutArrivalTimeGivesNoAlert() {
        assertNull(evaluateArrival(null));
    }

    @Test
    void testDefaultConstructor() {
        DelayRule defaultRule = new DelayRule();

        Alert alert = defaultRule.evaluate(new DeliveryEvent(infos, LocalTime.of(12, 20), DeliveryStatus.SUCCESS));

        assertNotNull(alert);
        assertNotNull(alert.timestamp());
    }
}
