package fr.pns.teamc.steat.delivery.ps7;

import fr.pns.teamc.steat.capacityPolicy.OpeningHours;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.delivery.BadDeliveryEvent;
import fr.pns.teamc.steat.delivery.BadDeliveryEventListener;
import fr.pns.teamc.steat.delivery.DeliveryEvent;
import fr.pns.teamc.steat.delivery.DeliveryEventListener;
import fr.pns.teamc.steat.delivery.DeliveryFailureStatus;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.DeliveryRequest;
import fr.pns.teamc.steat.delivery.DeliveryStatus;
import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class HttpDeliveryServiceTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final Instant NOW = LocalDateTime.of(2026, 11, 27, 11, 40).atZone(PARIS).toInstant();

    private final Location falafel = new Location("Caluire-et-Cuire", "Rue Pasteur", 0, 45.790296, 4.841807);
    private final Location campus = HttpDeliveryService.CAMPUS_LOCATIONS.get(0);
    private final Restaurant restaurant = new Restaurant("Falafel", falafel);

    private Ps7Client ps7;
    private MutableClock clock;
    private HttpDeliveryService service;
    private DeliveryEventListener listener;
    private BadDeliveryEventListener badListener;

    private static final class MutableClock extends Clock {
        private Instant instant;

        MutableClock(Instant instant) {
            this.instant = instant;
        }

        void advance(Duration duration) {
            instant = instant.plus(duration);
        }

        public ZoneId getZone() {
            return PARIS;
        }

        public Clock withZone(ZoneId zone) {
            return this;
        }

        public Instant instant() {
            return instant;
        }
    }

    @BeforeEach
    void setUp() {
        ps7 = mock(Ps7Client.class);
        clock = new MutableClock(NOW);
        service = new HttpDeliveryService(ps7, clock);
        listener = mock(DeliveryEventListener.class);
        badListener = mock(BadDeliveryEventListener.class);
        service.addDeliveryListener(listener);
        service.addBadDeliveryListener(badListener);
    }

    private void travelTakes(int minutes) {
        when(ps7.requestQuote(any())).thenReturn(new Ps7Quote("q-1", 4.5, "EUR", minutes, 8000, "later", null));
    }

    private Ps7Job job(String status, String deliveredAt, String reason) {
        return new Ps7Job("job-1", status, "c-1", "f-1", "2026-11-27T12:30:00Z", deliveredAt, reason, null);
    }

    private DeliveryInfos deliveryAt(LocalTime time) {
        return new DeliveryInfos(time, campus, "job-1");
    }

    @Test
    void testFirstSlotLeavesTimeForPreparationTravelAndTheCourier() {
        travelTakes(25);

        List<LocalTime> slots = service.getAvailableSlots(restaurant, campus, LocalDateTime.of(2026, 11, 27, 11, 55));

        assertEquals(LocalTime.of(13, 0), slots.get(0));
        assertEquals(LocalTime.of(13, 30), slots.get(1));
        assertEquals(LocalTime.of(23, 30), slots.get(slots.size() - 1));
    }

    @Test
    void testSlotOnTheExactEarliestTimeIsKept() {
        travelTakes(15);

        List<LocalTime> slots = service.getAvailableSlots(restaurant, campus, LocalDateTime.of(2026, 11, 27, 12, 0));

        assertEquals(LocalTime.of(12, 30), slots.get(0));
    }

    @Test
    void testSlotsRespectTheOpeningHours() {
        travelTakes(25);
        for (DayOfWeek day : DayOfWeek.values()) {
            restaurant.setOpeningHours(day, List.of(new OpeningHours(LocalTime.of(11, 0), LocalTime.of(14, 0), 2)));
        }

        List<LocalTime> slots = service.getAvailableSlots(restaurant, campus, LocalDateTime.of(2026, 11, 27, 11, 55));

        assertEquals(List.of(LocalTime.of(13, 0), LocalTime.of(13, 30), LocalTime.of(14, 0)), slots);
    }

    @Test
    void testNoSlotWhenItIsTooLateToday() {
        travelTakes(25);

        assertEquals(List.of(), service.getAvailableSlots(restaurant, campus, LocalDateTime.of(2026, 11, 27, 23, 40)));
    }

    @Test
    void simulationStartsOnlyWhenRequestedForAPaidPendingDelivery() {
        DeliveryInfos infos = deliveryAt(LocalTime.of(12, 30));
        service.completeDelivery(infos);
        verifyNoInteractions(ps7);
        when(ps7.getOrder(infos.deliveryId())).thenReturn(job(Ps7Job.PENDING, null, null));
        when(ps7.runDemoDelivery(infos.deliveryId(), NOW.plusSeconds(2)))
                .thenReturn(job(Ps7Job.DELIVERED, NOW.plusSeconds(7).toString(), null));

        DeliveryEvent preparing = service.simulateDelivery(infos.deliveryId());

        assertEquals(DeliveryStatus.PREPARING, preparing.status());
        verify(listener).onDeliveryUpdate(preparing);
        assertThrows(IllegalStateException.class, () -> service.simulateDelivery(infos.deliveryId()));
        verify(ps7, timeout(1000)).runDemoDelivery(infos.deliveryId(), NOW.plusSeconds(2));
    }

    @Test
    void aDeliveryTakenByACourierCannotBeSimulated() {
        DeliveryInfos infos = deliveryAt(LocalTime.of(12, 30));
        service.completeDelivery(infos);
        when(ps7.getOrder(infos.deliveryId())).thenReturn(job(Ps7Job.ACCEPTED, null, null));

        assertThrows(IllegalStateException.class, () -> service.simulateDelivery(infos.deliveryId()));
        verify(ps7, never()).runDemoDelivery(any(), any());
    }

    @Test
    void testSlotsAskPs7TheRouteToTheChosenLocation() {
        travelTakes(25);
        ArgumentCaptor<Ps7DeliveryRequest> sent = ArgumentCaptor.forClass(Ps7DeliveryRequest.class);

        service.getAvailableSlots(restaurant, campus, LocalDateTime.of(2026, 11, 27, 11, 55));

        verify(ps7).requestQuote(sent.capture());
        assertEquals(new Ps7Address("", "Rue Pasteur", "69300", "Caluire-et-Cuire", 45.790296, 4.841807), sent.getValue().restaurantAddress());
        assertEquals(Ps7AddressMapper.toPs7(campus), sent.getValue().userAddress());
        assertNull(sent.getValue().requestedDeliveryTime());
    }

    @Test
    void testAskForDeliverySendsTheRequestedTimeAndKeepsTheJobId() {
        travelTakes(25);
        when(ps7.acceptQuote("q-1")).thenReturn(job(Ps7Job.PENDING, null, null));
        ArgumentCaptor<Ps7DeliveryRequest> sent = ArgumentCaptor.forClass(Ps7DeliveryRequest.class);

        DeliveryInfos infos = service.askForDelivery(new DeliveryRequest(falafel, campus, LocalTime.of(13, 30), "Alice"));

        assertEquals(new DeliveryInfos(LocalTime.of(13, 30), campus, "job-1"), infos);
        verify(ps7).requestQuote(sent.capture());
        assertEquals("2026-11-27T13:30:00+01:00", sent.getValue().requestedDeliveryTime());
    }

    @Test
    void tomorrowDeliveryKeepsItsDateAfterMidnight() {
        var tonight = LocalDateTime.of(2026, 11, 27, 23, 45).atZone(PARIS).toInstant();
        clock.advance(Duration.between(NOW, tonight));
        travelTakes(12);
        when(ps7.acceptQuote("q-1")).thenReturn(job(Ps7Job.PENDING, null, null));
        LocalDate tomorrow = LocalDate.of(2026, 11, 28);

        DeliveryInfos infos = service.askForDelivery(new DeliveryRequest(falafel, campus, LocalTime.of(1, 0), "Alice", tomorrow));
        var sent = ArgumentCaptor.forClass(Ps7DeliveryRequest.class);
        verify(ps7).requestQuote(sent.capture());
        assertEquals("2026-11-28T01:00:00+01:00", sent.getValue().requestedDeliveryTime());
        assertEquals(tomorrow, infos.deliveryDate());

        when(ps7.getOrder(infos.deliveryId())).thenThrow(new Ps7Exception("PS7 cannot be reached", null));
        service.completeDelivery(infos);
        service.pollOnce();
        clock.advance(Duration.ofMinutes(30));
        service.pollOnce();
        assertEquals(1, service.ongoingDeliveries());
        verify(listener, never()).onDeliveryFailure(any());
    }

    @Test
    void testPs7DownAtPaymentGivesAFailedDelivery() {
        when(ps7.requestQuote(any())).thenThrow(new Ps7Exception("PS7 cannot be reached", null));

        DeliveryInfos infos = service.askForDelivery(new DeliveryRequest(falafel, campus, LocalTime.of(13, 30), "Alice"));
        DeliveryEvent event = service.completeDelivery(infos);

        assertTrue(infos.deliveryId().startsWith(HttpDeliveryService.UNAVAILABLE_PREFIX));
        assertEquals(DeliveryStatus.FAILED, event.status());
        verify(listener).onDeliveryFailure(event);
        verify(badListener).onBadDelivery(new BadDeliveryEvent(infos, DeliveryFailureStatus.DELIVERY_POINT_UNREACHABLE));
        assertEquals(0, service.ongoingDeliveries());
    }

    @Test
    void testDeliveryIsInProgressUntilPs7Answers() {
        when(ps7.getOrder("job-1")).thenReturn(job(Ps7Job.ACCEPTED, null, null));

        DeliveryEvent started = service.completeDelivery(deliveryAt(LocalTime.of(12, 30)));
        service.pollOnce();

        assertEquals(DeliveryStatus.IN_PROGRESS, started.status());
        verify(listener).onDeliveryUpdate(started);
        verifyNoMoreInteractions(listener);
        assertEquals(1, service.ongoingDeliveries());
    }

    @Test
    void testDeliveredJobIsASuccessAtTheRealTime() {
        when(ps7.getOrder("job-1")).thenReturn(job(Ps7Job.DELIVERED, "2026-11-27T11:47:00.1234567Z", null));
        DeliveryInfos infos = deliveryAt(LocalTime.of(12, 30));

        service.completeDelivery(infos);
        service.pollOnce();

        verify(listener).onDeliveryUpdate(new DeliveryEvent(infos, LocalTime.of(12, 47), DeliveryStatus.SUCCESS));
        verifyNoInteractions(badListener);
        assertEquals(0, service.ongoingDeliveries());
    }

    @Test
    void testFailedJobKeepsTheReasonOfTheCourier() {
        when(ps7.getOrder("job-1")).thenReturn(job(Ps7Job.FAILED, null, "CLIENT_NOT_FOUND"));
        DeliveryInfos infos = deliveryAt(LocalTime.of(12, 30));

        service.completeDelivery(infos);
        service.pollOnce();

        verify(listener).onDeliveryFailure(new DeliveryEvent(infos, null, DeliveryStatus.FAILED));
        verify(badListener).onBadDelivery(new BadDeliveryEvent(infos, DeliveryFailureStatus.CLIENT_NOT_FOUND));
    }

    @Test
    void testJobWithoutCourierIsAnUnreachableDeliveryPoint() {
        assertEquals(DeliveryFailureStatus.DELIVERY_POINT_UNREACHABLE, HttpDeliveryService.failureStatus("NO_COURIER"));
        assertEquals(DeliveryFailureStatus.DELIVERY_POINT_UNREACHABLE, HttpDeliveryService.failureStatus(null));
        assertEquals(DeliveryFailureStatus.CLIENT_NOT_FOUND, HttpDeliveryService.failureStatus("CLIENT_NOT_FOUND"));
    }

    @Test
    void testDeliveryEndsOnlyOnce() {
        when(ps7.getOrder("job-1")).thenReturn(job(Ps7Job.DELIVERED, "2026-11-27T11:47:00Z", null));

        service.completeDelivery(deliveryAt(LocalTime.of(12, 30)));
        service.pollOnce();
        service.pollOnce();

        verify(ps7, times(1)).getOrder("job-1");
        verify(listener, times(2)).onDeliveryUpdate(any());
    }

    @Test
    void testPs7DownWhileFollowingKeepsWaiting() {
        when(ps7.getOrder("job-1")).thenThrow(new Ps7Exception("PS7 cannot be reached", null));

        service.completeDelivery(deliveryAt(LocalTime.of(12, 30)));
        service.pollOnce();

        assertEquals(1, service.ongoingDeliveries());
        verify(listener, never()).onDeliveryFailure(any());
    }

    @Test
    void testNoNews30MinutesAfterTheRequestedTimeIsAFailure() {
        when(ps7.getOrder("job-1")).thenThrow(new Ps7Exception("PS7 cannot be reached", null));
        DeliveryInfos infos = deliveryAt(LocalTime.of(12, 30));
        service.completeDelivery(infos);

        clock.advance(Duration.ofMinutes(50));
        service.pollOnce();
        assertEquals(1, service.ongoingDeliveries());

        clock.advance(Duration.ofMinutes(31));
        service.pollOnce();

        assertEquals(0, service.ongoingDeliveries());
        verify(listener).onDeliveryFailure(new DeliveryEvent(infos, null, DeliveryStatus.FAILED));
        verify(badListener).onBadDelivery(new BadDeliveryEvent(infos, DeliveryFailureStatus.DELIVERY_POINT_UNREACHABLE));
    }

    @Test
    void testResumedDeliveryIsFollowedUntilPs7Answers() {
        String jobId = "8f14e45f-ceea-467f-a0e6-5e2b1c3d4a7b";
        DeliveryInfos infos = new DeliveryInfos(LocalTime.of(12, 30), campus, jobId);
        when(ps7.getOrder(jobId)).thenReturn(new Ps7Job(jobId, Ps7Job.DELIVERED, "c-1", "f-1", null, "2026-11-27T11:47:00Z", null, null));

        assertTrue(service.resume(infos));
        service.pollOnce();

        verify(listener).onDeliveryUpdate(new DeliveryEvent(infos, LocalTime.of(12, 47), DeliveryStatus.SUCCESS));
        assertEquals(0, service.ongoingDeliveries());
    }

    @Test
    void testResumeSendsNoEventByItself() {
        assertTrue(service.resume(new DeliveryInfos(LocalTime.of(12, 30), campus, "8f14e45f-ceea-467f-a0e6-5e2b1c3d4a7b")));

        verifyNoInteractions(listener, badListener);
        assertEquals(1, service.ongoingDeliveries());
    }

    @Test
    void testResumeKeepsOnlyPs7Jobs() {
        assertFalse(service.resume(new DeliveryInfos(LocalTime.of(12, 30), campus, "D1")));
        assertFalse(service.resume(new DeliveryInfos(LocalTime.of(12, 30), campus, HttpDeliveryService.UNAVAILABLE_PREFIX + "8f14e45f-ceea-467f-a0e6-5e2b1c3d4a7b")));
        assertFalse(service.resume(null));
        assertEquals(0, service.ongoingDeliveries());
    }

    @Test
    void testResumeDoesNotFollowTheSameJobTwice() {
        DeliveryInfos infos = new DeliveryInfos(LocalTime.of(12, 30), campus, "8f14e45f-ceea-467f-a0e6-5e2b1c3d4a7b");

        assertTrue(service.resume(infos));
        assertFalse(service.resume(infos));
        assertEquals(1, service.ongoingDeliveries());
    }

    @Test
    void testStatusCannotBeReportedByHandWithPs7() {
        assertThrows(IllegalStateException.class,
                () -> service.reportDelivery("job-1", DeliveryStatus.SUCCESS, null, null));
    }

    @Test
    void testCampusLocations() {
        assertEquals(3, service.getDeliveryLocations().size());
        assertTrue(service.getDeliveryLocations().contains(campus));
    }

    @Test
    void testBadArgumentsAreRefused() {
        LocalDateTime readyAt = LocalDateTime.of(2026, 11, 27, 12, 0);
        assertThrows(IllegalArgumentException.class, () -> new HttpDeliveryService(null));
        assertThrows(IllegalArgumentException.class, () -> service.getAvailableSlots(null, campus, readyAt));
        assertThrows(IllegalArgumentException.class, () -> service.getAvailableSlots(restaurant, null, readyAt));
        assertThrows(IllegalArgumentException.class, () -> service.getAvailableSlots(restaurant, campus, null));
        assertThrows(IllegalArgumentException.class, () -> service.askForDelivery(null));
        assertThrows(IllegalArgumentException.class, () -> service.completeDelivery(null));
    }

    @Test
    void testFirstSlotRounding() {
        assertEquals(LocalDateTime.of(2026, 11, 27, 12, 0), HttpDeliveryService.firstSlotFrom(LocalDateTime.of(2026, 11, 27, 12, 0)));
        assertEquals(LocalDateTime.of(2026, 11, 27, 12, 30), HttpDeliveryService.firstSlotFrom(LocalDateTime.of(2026, 11, 27, 12, 1)));
        assertEquals(LocalDateTime.of(2026, 11, 27, 13, 0), HttpDeliveryService.firstSlotFrom(LocalDateTime.of(2026, 11, 27, 12, 31)));
    }
}
