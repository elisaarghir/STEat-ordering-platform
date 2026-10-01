package fr.pns.teamc.steat.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class CatalogService {

    private final List<Restaurant> restaurants = new ArrayList<>();

    public Restaurant addRestaurant(String name) {
        Restaurant restaurant = new Restaurant(name);
        restaurants.add(restaurant);
        return restaurant;
    }

    public Restaurant getRestaurant(String name) {
        return restaurants.stream()
                .filter(restaurant -> restaurant.getName().equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown restaurant: " + name));
    }

    public void addDish(String restaurantName, Dish dish) {
        getRestaurant(restaurantName).addDish(dish);
    }

    public Stream<Restaurant> getRestaurants() {
        return restaurants.stream();
    }
}