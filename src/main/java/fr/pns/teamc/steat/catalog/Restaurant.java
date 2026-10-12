package fr.pns.teamc.steat.catalog;

import fr.pns.teamc.steat.other.Location;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class Restaurant {

    private final String name;
    private final RestaurantType restaurantType;
    private final Location location;
    private final List<Dish> dishes = new ArrayList<>();
    private final OpeningHours openingHours;

    public Restaurant(String name, RestaurantType restaurantType, Location location, OpeningHours openingHours) {
        if (openingHours == null) throw new IllegalArgumentException("Opening hours cannot be null");

        this.name = name;
        this.restaurantType = restaurantType;
        this.location = location;
        this.openingHours = openingHours;
    }

    public Restaurant(String name, Location location, OpeningHours openingHours) {
        this(name, RestaurantType.RESTAURANT, location, openingHours);
    }

    public RestaurantType getRestaurantType(){
        return restaurantType;
    }

    public Location getLocation(){
        return location;
    }

    public Dish getDish(String dishName) {
        return dishes.stream()
                .filter(dish -> dish.name().equals(dishName))
                .findFirst()
                .orElse(null);
    }

    public String getName() {
        return name;
    }

    public Stream<Dish> getDishes(){
        return dishes.stream();
    }

    public void addDish(Dish dish) {
        dishes.add(dish);
    }

    public OpeningHours getOpeningHours() {
        return openingHours;
    }

    public boolean isOpenAt(LocalDateTime dateTime) {
        return openingHours.isOpenAt(dateTime);
    }

    public LocalDateTime getNextOpeningDateTime(LocalDateTime dateTime) {
        return openingHours.getNextOpeningDateTime(dateTime);
    }
}
