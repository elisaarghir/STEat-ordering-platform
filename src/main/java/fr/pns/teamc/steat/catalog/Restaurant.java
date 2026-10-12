package fr.pns.teamc.steat.catalog;

import fr.pns.teamc.steat.capacityPolicy.CapacityPolicy;
import fr.pns.teamc.steat.capacityPolicy.OpeningHours;
import fr.pns.teamc.steat.capacityPolicy.OpeningSchedule;
import fr.pns.teamc.steat.capacityPolicy.PreparationSchedule;
import fr.pns.teamc.steat.capacityPolicy.TimeSlot;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.order.OrderItem;
import fr.pns.teamc.steat.other.Location;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class Restaurant {

    private final String name;
    private final RestaurantType restaurantType;
    private final Location location;
    private final List<Dish> dishes = new ArrayList<>();
    private final OpeningSchedule openingSchedule;
    private final PreparationSchedule preparationSchedule;
    private CapacityPolicy capacityPolicy;

    public Restaurant(String name, RestaurantType restaurantType, Location location) {
        this.name = name;
        this.restaurantType = restaurantType;
        this.location = location;
        this.openingSchedule = new OpeningSchedule();
        this.preparationSchedule = new PreparationSchedule();
    }

    public Restaurant(String name, Location location) {
        this(name, RestaurantType.RESTAURANT, location);
    }

    public RestaurantType getRestaurantType() {
        return restaurantType;
    }

    public Location getLocation() {
        return location;
    }

    public String getName() {
        return name;
    }

    public Dish getDish(String dishName) {
        return dishes.stream()
                .filter(dish -> dish.name().equals(dishName))
                .findFirst()
                .orElse(null);
    }

    public Stream<Dish> getDishes() {
        return dishes.stream();
    }

    public void addDish(Dish dish) {
        dishes.add(dish);
    }

    public OpeningSchedule getOpeningSchedule() {
        return openingSchedule;
    }

    public void setOpeningHours(DayOfWeek day, List<OpeningHours> openingHours) {
        openingSchedule.setOpeningHours(day, openingHours);
        openingHours.stream()
                .mapToInt(OpeningHours::numberOfCooks)
                .max()
                .ifPresent(preparationSchedule::ensureNumberOfCooks);
    }

    public boolean isOpenAt(LocalDateTime dateTime) {
        return openingSchedule.isOpenAt(dateTime);
    }

    public LocalDateTime getNextOpeningDateTime(LocalDateTime dateTime) {
        return openingSchedule.getNextOpeningDateTime(dateTime);
    }

    public PreparationSchedule getPreparationSchedule() {
        return preparationSchedule;
    }

    public CapacityPolicy getCapacityPolicy() {
        return capacityPolicy;
    }

    public void setCapacityPolicy(CapacityPolicy capacityPolicy) {
        if (capacityPolicy == null) throw new IllegalArgumentException("Capacity policy cannot be null");
        this.capacityPolicy = capacityPolicy;
    }

    public LocalDateTime getPreparationTime(Order order, LocalDateTime evaluationTime) {
        if (order == null) throw new IllegalArgumentException("Order cannot be null");
        if (order.getRestaurant() != this) throw new IllegalArgumentException("Order does not belong to this restaurant");
        if (evaluationTime == null) throw new IllegalArgumentException("Evaluation time cannot be null");
        if (capacityPolicy == null) throw new IllegalStateException("No capacity policy configured");

        return capacityPolicy.getPreparationTime(order, this, evaluationTime);
    }

    public LocalDateTime reservePreparation(Order order, LocalDateTime evaluationTime) {
        if (order == null) throw new IllegalArgumentException("Order cannot be null");
        if (order.getRestaurant() != this) throw new IllegalArgumentException("Order does not belong to this restaurant");
        if (evaluationTime == null) throw new IllegalArgumentException("Evaluation time cannot be null");
        if (capacityPolicy == null) throw new IllegalStateException("No capacity policy configured");

        return capacityPolicy.reservePreparation(order, this, evaluationTime);
    }

    public void addPreparation(int cookIndex, TimeSlot timeSlot, OrderItem orderItem) {
        preparationSchedule.addPreparation(cookIndex, timeSlot, orderItem);
    }

    public void addOrderToFixedSlot(TimeSlot timeSlot, Order order) {
        preparationSchedule.addOrderToFixedSlot(timeSlot, order);
    }
}
