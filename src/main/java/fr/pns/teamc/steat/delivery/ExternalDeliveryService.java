package fr.pns.teamc.steat.delivery;

import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.other.Location;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.IntStream;

public class ExternalDeliveryService implements DeliveryService {

    private static final Logger LOGGER = Logger.getLogger(ExternalDeliveryService.class.getName());

    static final List<LocalTime> TIME_SLOTS = List.of(
            LocalTime.of(12, 0),
            LocalTime.of(12, 30),
            LocalTime.of(13, 0),
            LocalTime.of(13, 30)
    );

    public static final List<LocalTime> ALL_DAY_SLOTS = IntStream.range(0, 48)
            .mapToObj(i -> LocalTime.of(i / 2, (i % 2) * 30))
            .toList();

    static final List<Location> CAMPUS_LOCATIONS = List.of(
            new Location("Biot", "Route des Colles", 930),
            new Location("Nice", "Avenue Valrose", 28),
            new Location("Nice", "Avenue des Diables Bleus", 24)
    );

    static final double FAILURE_PROBABILITY = 0.2;
    static final int MAX_DELAY_MINUTES = 30;

    private final Random random;
    private final List<LocalTime> timeSlots;
    private final List<DeliveryEventListener> deliveryEventSubscribers = new ArrayList<>();
    private final List<BadDeliveryEventListener> badDeliveryEventSubscribers = new ArrayList<>();
    private int nextDeliveryNumber = 1;

    public ExternalDeliveryService(Random random, List<LocalTime> timeSlots) {
        this.random = random;
        this.timeSlots = timeSlots;
    }

    public ExternalDeliveryService(Random random) {
        this(random, TIME_SLOTS);
    }

    public ExternalDeliveryService(List<LocalTime> timeSlots) {
        this(new Random(), timeSlots);
    }

    public ExternalDeliveryService() {
        this(new Random());
    }

    public List<LocalTime> getAvailableSlots(Restaurant restaurant, LocalDateTime readyAt) {
        if (restaurant == null) throw new IllegalArgumentException("Restaurant cannot be null");
        if (readyAt == null) throw new IllegalArgumentException("Ready time cannot be null");
        return timeSlots.stream()
                .filter(slot -> slot.isAfter(readyAt.toLocalTime()))
                .toList();
    }

    public List<Location> getDeliveryLocations() {
        return CAMPUS_LOCATIONS;
    }

    public DeliveryInfos askForDelivery(DeliveryRequest request) {
        if (request == null) throw new IllegalArgumentException("Delivery request cannot be null");
        String deliveryId = "D" + nextDeliveryNumber;
        nextDeliveryNumber++;
        return new DeliveryInfos(request.requestedTime(), request.deliveryLocation(), deliveryId);
    }

    public void addDeliveryListener(DeliveryEventListener listener) {
        deliveryEventSubscribers.add(listener);
    }
    public void addBadDeliveryListener(BadDeliveryEventListener listener){badDeliveryEventSubscribers.add(listener);}

    public DeliveryEvent completeDelivery(DeliveryInfos infos) {
        notifyListeners(new DeliveryEvent(infos, null, DeliveryStatus.IN_PROGRESS));

        DeliveryStatus status = DeliveryStatus.SUCCESS;
        if (random.nextDouble() < FAILURE_PROBABILITY) {
            status = DeliveryStatus.FAILED;
        }

        int delay = random.nextInt(MAX_DELAY_MINUTES + 1);
        LocalTime arrivalTime = infos.time().plusMinutes(delay);

        DeliveryEvent event = new DeliveryEvent(infos, arrivalTime, status);
        notifyListeners(event);

        if (status == DeliveryStatus.FAILED){
            DeliveryFailureStatus[] statuses = DeliveryFailureStatus.values();
            DeliveryFailureStatus failureStatus = statuses[random.nextInt(statuses.length)];
            notifyBadDeliveryListeners(new BadDeliveryEvent(infos, failureStatus));
        }

        return event;
    }

    private void notifyListeners(DeliveryEvent event) {
        for (DeliveryEventListener listener : deliveryEventSubscribers) {
            try {
                if (event.status() == DeliveryStatus.FAILED) {
                    listener.onDeliveryFailure(event);
                } else {
                    listener.onDeliveryUpdate(event);
                }
            } catch (RuntimeException e) {
                LOGGER.log(Level.WARNING, "A listener failed: {0}", e.getMessage());
            }
        }
    }

    private void notifyBadDeliveryListeners(BadDeliveryEvent event){
        badDeliveryEventSubscribers
                .forEach(l -> {l.onBadDelivery(event);});
    }
}
