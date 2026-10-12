package fr.pns.teamc.steat.delivery;

import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class DeliveryInfosTest {

    private final Location location = new Location("Biot", "Route des Colles", 930);

    // DeliveryInfos stores the time slot and the delivery location
    @Test
    void testDeliveryInfosRecord() {
        DeliveryInfos infos = new DeliveryInfos(LocalTime.of(12, 0), location, "D1");

        assertEquals(LocalTime.of(12, 0), infos.time());
        assertEquals(location, infos.location());
        assertEquals("D1", infos.deliveryId());
    }
}
