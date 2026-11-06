package fr.pns.teamc.steat.delivery;

import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class DeliveryRequestTest {

    private final Location restaurant = new Location("Nice", "Avenue Valrose", 28);
    private final Location campus = new Location("Biot", "Route des Colles", 930);
    private final LocalTime noon = LocalTime.of(12, 30);

    @Test
    void testRequestKeepsTheOrderData() {
        DeliveryRequest request = new DeliveryRequest(restaurant, campus, noon, "Bob");

        assertEquals(restaurant, request.pickupLocation());
        assertEquals(campus, request.deliveryLocation());
        assertEquals(noon, request.requestedTime());
        assertEquals("Bob", request.recipientName());
    }

    @Test
    void testRequestNeedsAPickupLocation() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new DeliveryRequest(null, campus, noon, "Bob"));

        assertEquals("Pickup location cannot be null", exception.getMessage());
    }

    @Test
    void testRequestNeedsADeliveryLocation() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new DeliveryRequest(restaurant, null, noon, "Bob"));

        assertEquals("Delivery location cannot be null", exception.getMessage());
    }

    @Test
    void testRequestNeedsARequestedTime() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new DeliveryRequest(restaurant, campus, null, "Bob"));

        assertEquals("Requested time cannot be null", exception.getMessage());
    }

    @Test
    void testRequestNeedsARecipient() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new DeliveryRequest(restaurant, campus, noon, " "));

        assertEquals("Recipient name cannot be empty", exception.getMessage());
    }
}
