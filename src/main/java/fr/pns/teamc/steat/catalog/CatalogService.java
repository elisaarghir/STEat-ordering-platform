package fr.pns.teamc.steat.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class CatalogService {

    private final List<Restaurant> restaurants = new ArrayList<>();
    private Catalog catalog;

    public void addRestaurant(Restaurant restaurant) {
        restaurants.add(restaurant);
        updateCatalog();
    }

    public Restaurant getRestaurant(String name) {
        return restaurants.stream()
                .filter(restaurant -> restaurant.getName().equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown restaurant: " + name));
    }

    public Catalog getCatalog(){
        return this.catalog;
    }

    public void addDish(String restaurantName, Dish dish) {
        getRestaurant(restaurantName).addDish(dish);
        updateCatalog();
    }

    public Stream<Restaurant> getRestaurants() {
        return restaurants.stream();
    }

    private void updateCatalog(){
        this.catalog = new Catalog(restaurants.stream().map(RestaurantInfos::from));
    }
}