package fr.pns.teamc.steat.capacityPolicy;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class TimeSlotTest {

    private final LocalDateTime startTime = LocalDateTime.of(2026, 10, 12, 12, 0);
    private final LocalDateTime endTime = startTime.plusMinutes(20);

    @Test
    void testTimeSlotKeepsItsTimeRange() {
        TimeSlot timeSlot = new TimeSlot(startTime, endTime);

        assertEquals(startTime, timeSlot.startTime());
        assertEquals(endTime, timeSlot.endTime());
    }

    @Test
    void testInvalidTimeRangeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new TimeSlot(null, endTime));
        assertThrows(IllegalArgumentException.class, () -> new TimeSlot(startTime, null));
        assertThrows(IllegalArgumentException.class, () -> new TimeSlot(startTime, startTime));
        assertThrows(IllegalArgumentException.class, () -> new TimeSlot(endTime, startTime));
    }

    @Test
    void testOverlappingTimeSlotIsDetected() {
        TimeSlot timeSlot = new TimeSlot(startTime, endTime);

        assertTrue(timeSlot.overlaps(new TimeSlot(startTime.plusMinutes(10), endTime.plusMinutes(10))));
    }

    @Test
    void testAdjacentTimeSlotsDoNotOverlap() {
        TimeSlot timeSlot = new TimeSlot(startTime, endTime);

        assertFalse(timeSlot.overlaps(new TimeSlot(endTime, endTime.plusMinutes(10))));
        assertFalse(timeSlot.overlaps(new TimeSlot(startTime.minusMinutes(10), startTime)));
    }

    @Test
    void testNullTimeSlotCannotBeCompared() {
        TimeSlot timeSlot = new TimeSlot(startTime, endTime);

        assertThrows(IllegalArgumentException.class, () -> timeSlot.overlaps(null));
    }
}
