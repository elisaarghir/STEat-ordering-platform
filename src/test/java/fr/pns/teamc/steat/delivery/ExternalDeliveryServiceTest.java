package fr.pns.teamc.steat.delivery;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ExternalDeliveryServiceTest {

    private DeliveryService deliveryService;

    @BeforeEach
    void setUp() {
        deliveryService = new ExternalDeliveryService(new Random(42));
    }

    // R4 – the delivery service answers with delivery infos
    @Test
    void testAskForDeliveryNotNull() {
        DeliveryInfos infos = deliveryService.askForDelivery();

        assertNotNull(infos);
        assertNotNull(infos.location());
    }

    // R4 – the delivery time is always one of the proposed time slots
    @Test
    void testAskForDeliveryGivesValidTimeSlot() {
        for (int i = 0; i < 100; i++) {
            DeliveryInfos infos = deliveryService.askForDelivery();
            assertTrue(ExternalDeliveryService.TIME_SLOTS.contains(infos.time()));
        }
    }

    // the delivery location is always a campus location
    @Test
    void testAskForDeliveryGivesCampusLocation() {
        for (int i = 0; i < 100; i++) {
            DeliveryInfos infos = deliveryService.askForDelivery();
            assertTrue(ExternalDeliveryService.CAMPUS_LOCATIONS.contains(infos.location()));
        }
    }

    // the default constructor works
    @Test
    void testDefaultConstructor() {
        DeliveryService service = new ExternalDeliveryService();

        assertNotNull(service.askForDelivery());
    }
}
