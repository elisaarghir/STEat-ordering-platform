package fr.pns.teamc.steat.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class CatalogService {

    private final List<Restaurant> restaurants = new ArrayList<>();

    public void addRestaurant(Restaurant restaurant) {
        restaurants.add(restaurant);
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

    public void addDiscount(Restaurant restaurant, int amount){
        if(!restaurants.contains(restaurant)) throw new IllegalArgumentException("This restaurant doesn't exist");
        restaurant.addDiscount(amount);
    }
}