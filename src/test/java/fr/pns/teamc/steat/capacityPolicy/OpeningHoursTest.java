package fr.pns.teamc.steat.capacityPolicy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class OpeningHoursTest {

    private OpeningHours openingHours;
    private LocalDate date;

    @BeforeEach
    void setUp() {
        openingHours = new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2);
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
    void testInvalidOpeningPeriodIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new OpeningHours(LocalTime.of(14, 0), LocalTime.of(12, 0), 2));
    }

    @Test
    void testNumberOfCooksIsConfiguredForOpeningPeriod() {
        assertEquals(2, openingHours.numberOfCooks());
    }

    @Test
    void testInvalidNumberOfCooksIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 0));
        assertThrows(IllegalArgumentException.class,
                () -> new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), -1));
    }
}
