package fr.pns.teamc.steat.delivery;

import fr.pns.teamc.steat.other.Location;

import java.time.LocalTime;
import java.util.List;
import java.util.Random;

public class ExternalDeliveryService implements DeliveryService {

    static final List<LocalTime> TIME_SLOTS = List.of(
            LocalTime.of(12, 0),
            LocalTime.of(12, 30),
            LocalTime.of(13, 0),
            LocalTime.of(13, 30)
    );

    static final List<Location> CAMPUS_LOCATIONS = List.of(
            new Location("Biot", "Route des Colles", 930),
            new Location("Nice", "Avenue Valrose", 28),
            new Location("Nice", "Avenue des Diables Bleus", 24)
    );

    private final Random random;

    public ExternalDeliveryService(Random random) {
        this.random = random;
    }

    public ExternalDeliveryService() {
        this(new Random());
    }

    public DeliveryInfos askForDelivery() {
        LocalTime time = TIME_SLOTS.get(random.nextInt(TIME_SLOTS.size()));
        Location location = CAMPUS_LOCATIONS.get(random.nextInt(CAMPUS_LOCATIONS.size()));
        return new DeliveryInfos(time, location);
    }
}
