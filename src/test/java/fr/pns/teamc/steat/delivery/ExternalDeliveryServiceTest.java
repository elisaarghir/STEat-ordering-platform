package fr.pns.teamc.steat.delivery;

import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ExternalDeliveryServiceTest {

    private DeliveryService deliveryService;
    private final DeliveryInfos infos = new DeliveryInfos(LocalTime.of(12, 0), new Location("Nice", "Avenue Valrose", 28), "D1");
    private final Restaurant restaurant = new Restaurant("PolyPizza", new Location("Nice", "Avenue Valrose", 28));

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

    private ExternalDeliveryService serviceWith(double statusDraw, int delayMinutes) {
        Random random = mock(Random.class);
        when(random.nextDouble()).thenReturn(statusDraw);
        when(random.nextInt(ExternalDeliveryService.MAX_DELAY_MINUTES + 1)).thenReturn(delayMinutes);
        return new ExternalDeliveryService(random);
    }

    @Test
    void testCompleteDeliverySuccessNotifiesUpdate() {
        ExternalDeliveryService service = serviceWith(0.5, 10);
        DeliveryEventListener listener = mock(DeliveryEventListener.class);
        service.addDeliveryListener(listener);

        DeliveryEvent event = service.completeDelivery(infos);

        assertEquals(DeliveryStatus.SUCCESS, event.status());
        verify(listener).onDeliveryUpdate(event);
        verify(listener, never()).onDeliveryFailure(any());
    }

    @Test
    void testCompleteDeliveryFailureNotifiesFailure() {
        ExternalDeliveryService service = serviceWith(0.1, 10);
        DeliveryEventListener listener = mock(DeliveryEventListener.class);
        service.addDeliveryListener(listener);

        DeliveryEvent event = service.completeDelivery(infos);

        assertEquals(DeliveryStatus.FAILED, event.status());
        verify(listener).onDeliveryFailure(event);
        verify(listener, never()).onDeliveryUpdate(event);
    }

    @Test
    void testCompleteDeliverySendsInProgressBeforeFinalState() {
        ExternalDeliveryService service = serviceWith(0.5, 5);
        DeliveryEventListener listener = mock(DeliveryEventListener.class);
        service.addDeliveryListener(listener);

        DeliveryEvent finalEvent = service.completeDelivery(infos);

        InOrder inOrder = inOrder(listener);
        inOrder.verify(listener).onDeliveryUpdate(new DeliveryEvent(infos, null, DeliveryStatus.IN_PROGRESS));
        inOrder.verify(listener).onDeliveryUpdate(finalEvent);
    }

    @Test
    void testFailedDeliveryIsInProgressFirst() {
        ExternalDeliveryService service = serviceWith(0.1, 5);
        DeliveryEventListener listener = mock(DeliveryEventListener.class);
        service.addDeliveryListener(listener);

        DeliveryEvent finalEvent = service.completeDelivery(infos);

        InOrder inOrder = inOrder(listener);
        inOrder.verify(listener).onDeliveryUpdate(new DeliveryEvent(infos, null, DeliveryStatus.IN_PROGRESS));
        inOrder.verify(listener).onDeliveryFailure(finalEvent);
    }

    @Test
    void testAskForDeliveryGivesUniqueDeliveryIds() {
        DeliveryInfos first = deliveryService.askForDelivery();
        DeliveryInfos second = deliveryService.askForDelivery();

        assertEquals("D1", first.deliveryId());
        assertEquals("D2", second.deliveryId());
    }

    @Test
    void testCompleteDeliveryAtFailureProbabilityIsSuccess() {
        ExternalDeliveryService service = serviceWith(ExternalDeliveryService.FAILURE_PROBABILITY, 0);

        assertEquals(DeliveryStatus.SUCCESS, service.completeDelivery(infos).status());
    }

    @Test
    void testCompleteDeliveryEventHoldsInfosAndArrivalTime() {
        ExternalDeliveryService service = serviceWith(0.5, 17);

        DeliveryEvent event = service.completeDelivery(infos);

        assertEquals(infos, event.infos());
        assertEquals(LocalTime.of(12, 17), event.actualArrivalTime());
    }

    @Test
    void testCompleteDeliveryArrivalTimeWithinMaxDelay() {
        ExternalDeliveryService service = new ExternalDeliveryService(new Random(42));

        for (int i = 0; i < 100; i++) {
            DeliveryEvent event = service.completeDelivery(infos);
            LocalTime arrival = event.actualArrivalTime();
            assertFalse(arrival.isBefore(infos.time()));
            assertFalse(arrival.isAfter(infos.time().plusMinutes(ExternalDeliveryService.MAX_DELAY_MINUTES)));
        }
    }

    @Test
    void testCompleteDeliveryNotifiesAllListeners() {
        ExternalDeliveryService service = serviceWith(0.5, 0);
        DeliveryEventListener first = mock(DeliveryEventListener.class);
        DeliveryEventListener second = mock(DeliveryEventListener.class);
        service.addDeliveryListener(first);
        service.addDeliveryListener(second);

        DeliveryEvent event = service.completeDelivery(infos);

        verify(first).onDeliveryUpdate(event);
        verify(second).onDeliveryUpdate(event);
    }

    @Test
    void testCompleteDeliveryWithoutListeners() {
        ExternalDeliveryService service = serviceWith(0.5, 0);

        assertDoesNotThrow(() -> service.completeDelivery(infos));
    }

    @Test
    void testFailingListenerDoesNotStopOthers() {
        ExternalDeliveryService service = serviceWith(0.1, 0);
        DeliveryEventListener failing = mock(DeliveryEventListener.class);
        doThrow(new RuntimeException("monitor down")).when(failing).onDeliveryFailure(any());
        DeliveryEventListener other = mock(DeliveryEventListener.class);
        service.addDeliveryListener(failing);
        service.addDeliveryListener(other);

        DeliveryEvent event = assertDoesNotThrow(() -> service.completeDelivery(infos));

        verify(other).onDeliveryFailure(event);
    }

    @Test
    void testAskForDeliveryDoesNotNotifyListeners() {
        ExternalDeliveryService service = new ExternalDeliveryService(new Random(42));
        DeliveryEventListener listener = mock(DeliveryEventListener.class);
        service.addDeliveryListener(listener);

        service.askForDelivery();

        verifyNoInteractions(listener);
    }

    @Test
    void testListenersDoNotChangeAskForDelivery() {
        ExternalDeliveryService withoutListener = new ExternalDeliveryService(new Random(42));
        ExternalDeliveryService withListener = new ExternalDeliveryService(new Random(42));
        withListener.addDeliveryListener(mock(DeliveryEventListener.class));

        for (int i = 0; i < 20; i++) {
            assertEquals(withoutListener.askForDelivery(), withListener.askForDelivery());
        }
    }

    @Test
    void testAvailableSlotsAreAfterTheReadyTime() {
        List<LocalTime> slots = deliveryService.getAvailableSlots(restaurant, LocalDateTime.of(2026, 11, 2, 12, 15));

        assertEquals(List.of(LocalTime.of(12, 30), LocalTime.of(13, 0), LocalTime.of(13, 30)), slots);
    }

    @Test
    void testSlotAtTheReadyTimeIsNotAvailable() {
        List<LocalTime> slots = deliveryService.getAvailableSlots(restaurant, LocalDateTime.of(2026, 11, 2, 12, 30));

        assertEquals(List.of(LocalTime.of(13, 0), LocalTime.of(13, 30)), slots);
    }

    @Test
    void testNoSlotWhenTheOrderIsReadyTooLate() {
        List<LocalTime> slots = deliveryService.getAvailableSlots(restaurant, LocalDateTime.of(2026, 11, 2, 14, 0));

        assertTrue(slots.isEmpty());
    }

    @Test
    void testAvailableSlotsNeedAReadyTime() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> deliveryService.getAvailableSlots(restaurant, null));

        assertEquals("Ready time cannot be null", exception.getMessage());
    }

    @Test
    void testAvailableSlotsNeedARestaurant() {
        LocalDateTime readyAt = LocalDateTime.of(2026, 11, 2, 12, 0);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> deliveryService.getAvailableSlots(null, readyAt));

        assertEquals("Restaurant cannot be null", exception.getMessage());
    }

    @Test
    void testDeliveryLocationsAreTheCampusLocations() {
        assertEquals(ExternalDeliveryService.CAMPUS_LOCATIONS, deliveryService.getDeliveryLocations());
    }

    private DeliveryRequest requestFor(String recipient) {
        return new DeliveryRequest(new Location("Nice", "Avenue Valrose", 28), new Location("Biot", "Route des Colles", 930), LocalTime.of(13, 0), recipient);
    }

    @Test
    void testDeliveryIsPlannedAtTheRequestedTimeAndLocation() {
        DeliveryInfos infos = deliveryService.askForDelivery(requestFor("Bob"));

        assertEquals(LocalTime.of(13, 0), infos.time());
        assertEquals(new Location("Biot", "Route des Colles", 930), infos.location());
    }

    @Test
    void testEachRequestGetsANewDeliveryReference() {
        DeliveryInfos first = deliveryService.askForDelivery(requestFor("Bob"));
        DeliveryInfos second = deliveryService.askForDelivery(requestFor("Alice"));

        assertEquals("D1", first.deliveryId());
        assertEquals("D2", second.deliveryId());
    }

    @Test
    void testDeliveryNeedsARequest() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> deliveryService.askForDelivery(null));

        assertEquals("Delivery request cannot be null", exception.getMessage());
    }

    @Test
    void testAskingForADeliveryDoesNotNotifyListeners() {
        ExternalDeliveryService service = new ExternalDeliveryService(new Random(42));
        DeliveryEventListener listener = mock(DeliveryEventListener.class);
        service.addDeliveryListener(listener);

        service.askForDelivery(requestFor("Bob"));

        verifyNoInteractions(listener);
    }
}
