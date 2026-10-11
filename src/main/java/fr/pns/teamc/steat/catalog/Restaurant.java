package fr.pns.teamc.steat.catalog;

import fr.pns.teamc.steat.other.Location;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public class Restaurant {

    private final String name;
    private final RestaurantType restaurantType;
    private final Location location;
    private final List<Dish> dishes = new ArrayList<>();
    private final Set<Dish> unavailableDishes = new HashSet<>();

    public Restaurant(String name, RestaurantType restaurantType, Location location) {
        this.name = name;
        this.restaurantType = restaurantType;
        this.location = location;
    }

    public Restaurant(String name, Location location){
        this(name, RestaurantType.RESTAURANT, location);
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

    // A dish is available when it is on the menu and not discontinued / out of stock
    public boolean isDishAvailable(Dish dish) {
        return dishes.contains(dish) && !unavailableDishes.contains(dish);
    }

    public void setDishAvailable(Dish dish, boolean available) {
        if (!dishes.contains(dish)) {
            throw new IllegalArgumentException("Unknown dish: " + dish.name());
        }
        if (available) {
            unavailableDishes.remove(dish);
        } else {
            unavailableDishes.add(dish);
        }
    }

    public Stream<Dish> getAvailableDishes() {
        return dishes.stream().filter(this::isDishAvailable);
    }
}
