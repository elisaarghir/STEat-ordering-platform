package fr.pns.teamc.steat.catalog;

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

    public Restaurant(String name, RestaurantType restaurantType, Location location) {
        this(name, restaurantType, location, 1);
    }

    public Restaurant(String name, RestaurantType restaurantType, Location location, int numberOfCooks) {
        this.name = name;
        this.restaurantType = restaurantType;
        this.location = location;
        this.openingSchedule = new OpeningSchedule();
        this.preparationSchedule = new PreparationSchedule(numberOfCooks);
    }

    public Restaurant(String name, Location location) {
        this(name, RestaurantType.RESTAURANT, location);
    }

    public RestaurantType getRestaurantType(){
        return restaurantType;
    }

    public Location getLocation(){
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

    public Stream<Dish> getDishes(){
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

    public void addPreparation(int cookIndex, TimeSlot timeSlot, OrderItem orderItem) {
        preparationSchedule.addPreparation(cookIndex, timeSlot, orderItem);
    }

    public void addOrderToFixedSlot(TimeSlot timeSlot, Order order) {
        preparationSchedule.addOrderToFixedSlot(timeSlot, order);
    }
}
