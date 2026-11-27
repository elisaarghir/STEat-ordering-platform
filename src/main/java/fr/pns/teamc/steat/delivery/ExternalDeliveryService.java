package fr.pns.teamc.steat.delivery;

import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.other.Location;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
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
            new Location("Lyon", "Cours Albert Thomas", 6),
            new Location("Lyon", "Quai Claude Bernard", 18),
            new Location("Lyon", "Parvis Rene Descartes", 15)
    );

    static final double FAILURE_PROBABILITY = 0.2;
    static final int MAX_DELAY_MINUTES = 30;

    private final Random random;
    private final List<LocalTime> timeSlots;
    private final List<DeliveryEventListener> deliveryEventSubscribers = new ArrayList<>();
    private final List<BadDeliveryEventListener> badDeliveryEventSubscribers = new ArrayList<>();
    private final boolean waitForReports;
    private final Map<String, DeliveryInfos> ongoingDeliveries = new ConcurrentHashMap<>();
    private int nextDeliveryNumber = 1;

    public ExternalDeliveryService(Random random, List<LocalTime> timeSlots, boolean waitForReports) {
        this.random = random;
        this.timeSlots = timeSlots;
        this.waitForReports = waitForReports;
    }

    public ExternalDeliveryService(Random random, List<LocalTime> timeSlots) {
        this(random, timeSlots, false);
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

    public List<LocalTime> getAvailableSlots(Restaurant restaurant, Location deliveryLocation, LocalDateTime readyAt) {
        if (restaurant == null) throw new IllegalArgumentException("Restaurant cannot be null");
        if (deliveryLocation == null) throw new IllegalArgumentException("Delivery location cannot be null");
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
        DeliveryEvent started = new DeliveryEvent(infos, null, DeliveryStatus.IN_PROGRESS);
        notifyListeners(started);
        if (waitForReports) {
            ongoingDeliveries.put(infos.deliveryId(), infos);
            return started;
        }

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

    public DeliveryEvent reportDelivery(String deliveryId, DeliveryStatus status, LocalTime arrivalTime, DeliveryFailureStatus reason) {
        if (status != DeliveryStatus.SUCCESS && status != DeliveryStatus.FAILED) {
            throw new IllegalArgumentException("A delivery report must be SUCCESS or FAILED");
        }
        DeliveryInfos infos = ongoingDeliveries.remove(deliveryId);
        if (infos == null) {
            throw new IllegalArgumentException("No delivery in progress with the id " + deliveryId);
        }

        LocalTime arrival = arrivalTime != null || status == DeliveryStatus.FAILED ? arrivalTime : LocalTime.now();
        DeliveryEvent event = new DeliveryEvent(infos, arrival, status);
        notifyListeners(event);

        if (status == DeliveryStatus.FAILED) {
            DeliveryFailureStatus failureStatus = reason != null ? reason : DeliveryFailureStatus.DELIVERY_POINT_UNREACHABLE;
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
