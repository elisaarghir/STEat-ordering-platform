package fr.pns.teamc.steat.catalog;

import java.time.LocalDateTime;
import java.time.LocalTime;

public record OpeningHours(LocalTime openingTime, LocalTime closingTime) {
    public OpeningHours {
        if (openingTime == null) throw new IllegalArgumentException("Opening time cannot be null");
        if (closingTime == null) throw new IllegalArgumentException("Closing time cannot be null");
        if (!openingTime.isBefore(closingTime)) throw new IllegalArgumentException("Opening time must be before closing time");
    }

    public boolean isOpenAt(LocalDateTime dateTime) {
        if (dateTime == null) throw new IllegalArgumentException("Date and time cannot be null");

        LocalTime time = dateTime.toLocalTime();

        return !time.isBefore(openingTime) && time.isBefore(closingTime);
    }

    public LocalDateTime getNextOpeningDateTime(LocalDateTime dateTime) {
        if (dateTime == null) throw new IllegalArgumentException("Date and time cannot be null");

        if (isOpenAt(dateTime))
            return dateTime;

        if (dateTime.toLocalTime().isBefore(openingTime))
            return dateTime.toLocalDate().atTime(openingTime);

        return dateTime.toLocalDate().plusDays(1).atTime(openingTime);
    }
}