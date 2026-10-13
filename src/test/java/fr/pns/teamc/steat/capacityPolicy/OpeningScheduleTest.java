package fr.pns.teamc.steat.capacityPolicy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpeningScheduleTest {

    private OpeningSchedule schedule;
    private LocalDate monday;

    @BeforeEach
    void setUp() {
        schedule = new OpeningSchedule();
        monday = LocalDate.of(2026, 10, 12);
    }

    @Test
    void testDifferentDaysCanHaveDifferentOpeningHours() {
        schedule.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2)));

        schedule.setOpeningHours(DayOfWeek.TUESDAY, List.of(new OpeningHours(LocalTime.of(18, 0), LocalTime.of(22, 0), 3)));

        assertTrue(schedule.isOpenAt(monday.atTime(13, 0)));
        assertFalse(schedule.isOpenAt(monday.atTime(19, 0)));
        assertTrue(schedule.isOpenAt(monday.plusDays(1).atTime(19, 0)));
    }

    @Test
    void testDayCanHaveSeveralOpeningPeriods() {
        schedule.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2), new OpeningHours(LocalTime.of(19, 0), LocalTime.of(22, 0), 4)));

        assertTrue(schedule.isOpenAt(monday.atTime(13, 0)));
        assertFalse(schedule.isOpenAt(monday.atTime(16, 0)));
        assertTrue(schedule.isOpenAt(monday.atTime(20, 0)));
    }

    @Test
    void testDayWithoutOpeningHoursIsClosed() {
        assertFalse(schedule.isOpenAt(monday.atTime(13, 0)));
    }

    @Test
    void testOpeningHoursCanBeReconfigured() {
        schedule.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2)));

        schedule.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(18, 0), LocalTime.of(22, 0), 3)));

        assertFalse(schedule.isOpenAt(monday.atTime(13, 0)));
        assertTrue(schedule.isOpenAt(monday.atTime(19, 0)));
    }

    @Test
    void testNextOpeningUsesNextPeriodOfSameDay() {
        schedule.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(19, 0), LocalTime.of(22, 0), 4), new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2)));

        assertEquals(monday.atTime(19, 0), schedule.getNextOpeningDateTime(monday.atTime(15, 0)));
    }

    @Test
    void testNextOpeningSkipsClosedDays() {
        schedule.setOpeningHours(DayOfWeek.MONDAY,List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2)));

        schedule.setOpeningHours(DayOfWeek.THURSDAY,List.of(new OpeningHours(LocalTime.of(10, 0), LocalTime.of(12, 0), 1)));

        assertEquals(monday.plusDays(3).atTime(10, 0),schedule.getNextOpeningDateTime(monday.atTime(15, 0)));
    }

    @Test
    void testNextOpeningCanBeInFollowingWeek() {
        schedule.setOpeningHours(DayOfWeek.MONDAY,List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2)));

        assertEquals(monday.plusWeeks(1).atTime(12, 0),schedule.getNextOpeningDateTime(monday.atTime(14, 0)));
    }

    @Test
    void testCurrentDateTimeIsReturnedWhenRestaurantIsOpen() {
        schedule.setOpeningHours(DayOfWeek.MONDAY,List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2)));

        LocalDateTime dateTime = monday.atTime(13, 0);

        assertEquals(dateTime, schedule.getNextOpeningDateTime(dateTime));
    }

    @Test
    void testNoOpeningHoursThrowsException() {
        assertThrows(IllegalStateException.class,() -> schedule.getNextOpeningDateTime(monday.atTime(13, 0)));
    }

    @Test
    void testNullDayIsRejected() {
        assertThrows(IllegalArgumentException.class,() -> schedule.setOpeningHours(null, List.of()));
    }

    @Test
    void testNullOpeningHoursListIsRejected() {
        assertThrows(IllegalArgumentException.class,() -> schedule.setOpeningHours(DayOfWeek.MONDAY, null));
    }

    @Test
    void testOpeningHoursListContainingNullIsRejected() {
        assertThrows(IllegalArgumentException.class,() -> schedule.setOpeningHours(DayOfWeek.MONDAY, java.util.Arrays.asList(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2), null)));
    }

    @Test
    void testNullDateTimeIsRejected() {
        assertThrows(IllegalArgumentException.class,() -> schedule.isOpenAt(null));

        assertThrows(IllegalArgumentException.class,() -> schedule.getNextOpeningDateTime(null));
    }

    @Test
    void testOverlappingOpeningHoursAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> schedule.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2), new OpeningHours(LocalTime.of(13, 0), LocalTime.of(15, 0), 3))));
    }

    @Test
    void testAdjacentOpeningHoursAreAccepted() {
        schedule.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2), new OpeningHours(LocalTime.of(14, 0), LocalTime.of(18, 0), 3)));

        assertEquals(2, schedule.getOpeningHours(DayOfWeek.MONDAY).size());
    }

    @Test
    void testTimeSlotInsideOpeningPeriodIsAccepted() {
        schedule.setOpeningHours(DayOfWeek.MONDAY,
                List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2)));

        assertTrue(schedule.isOpenDuring(new TimeSlot(monday.atTime(12, 30), monday.atTime(13, 0))));
    }

    @Test
    void testTimeSlotEndingAtClosingTimeIsAccepted() {
        schedule.setOpeningHours(DayOfWeek.MONDAY,
                List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2)));

        assertTrue(schedule.isOpenDuring(new TimeSlot(monday.atTime(13, 30), monday.atTime(14, 0))));
    }

    @Test
    void testTimeSlotOutsideOpeningPeriodIsRejected() {
        schedule.setOpeningHours(DayOfWeek.MONDAY,
                List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2)));

        assertFalse(schedule.isOpenDuring(new TimeSlot(monday.atTime(11, 30), monday.atTime(12, 30))));
        assertFalse(schedule.isOpenDuring(new TimeSlot(monday.atTime(13, 30), monday.atTime(14, 30))));
        assertFalse(schedule.isOpenDuring(new TimeSlot(monday.atTime(13, 30), monday.plusDays(1).atTime(12, 30))));
    }

    @Test
    void testNullTimeSlotIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> schedule.isOpenDuring(null));
    }
}
