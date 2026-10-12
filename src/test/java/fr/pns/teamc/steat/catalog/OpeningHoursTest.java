package fr.pns.teamc.steat.catalog;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class OpeningHoursTest {

    private OpeningHours openingHours;
    private LocalDate date;

    @BeforeEach
    void setUp() {
        openingHours = new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0));
        date = LocalDate.of(2026, 10, 11);
    }

    @Test
    void testOpeningTimeIsIncluded() {
        assertTrue(openingHours.isOpenAt(date.atTime(12, 0)));
    }

    @Test
    void testTimeBeforeOpeningIsExcluded() {
        assertFalse(openingHours.isOpenAt(date.atTime(11, 59)));
    }

    @Test
    void testTimeBeforeClosingIsIncluded() {
        assertTrue(openingHours.isOpenAt(date.atTime(13, 59)));
    }

    @Test
    void testClosingTimeIsExcluded() {
        assertFalse(openingHours.isOpenAt(date.atTime(14, 0)));
    }

    @Test
    void testNextOpeningIsSameDayBeforeOpening() {
        assertEquals(date.atTime(12, 0), openingHours.getNextOpeningDateTime(date.atTime(10, 0)));
    }

    @Test
    void testNextOpeningIsFollowingDayAtClosingTime() {
        assertEquals(date.plusDays(1).atTime(12, 0), openingHours.getNextOpeningDateTime(date.atTime(14, 0)));
    }

    @Test
    void testCurrentDateTimeIsReturnedWhenOpen() {
        LocalDateTime dateTime = date.atTime(13, 0);

        assertEquals(dateTime, openingHours.getNextOpeningDateTime(dateTime));
    }

    @Test
    void testInvalidOpeningPeriodIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new OpeningHours(LocalTime.of(14, 0), LocalTime.of(12, 0)));
    }
}