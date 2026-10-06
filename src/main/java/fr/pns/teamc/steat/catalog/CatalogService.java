package fr.pns.teamc.steat.catalog;

import fr.pns.teamc.steat.other.Location;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

public class CatalogService {

    private final List<Restaurant> restaurants = new ArrayList<>();
    private final Random random;
    private static final List<Location> LOCATIONS = List.of(
            new Location("Biot", "Route des Colles", 930),
            new Location("Valbonne", "Route des Lucioles", 2000),
            new Location("Antibes", "Avenue Jules Grec", 250),
            new Location("Sophia Antipolis", "Rue Albert Einstein", 400),
            new Location("Mougins", "Chemin de Font de Currault", 120)
    );

    public CatalogService() {
        this(new Random());
    }

    CatalogService(Random random) {
        this.random = random;
        populate();
    }

    private RestaurantType randomRestaurantType() {
        RestaurantType[] types = RestaurantType.values();
        return types[random.nextInt(types.length)];
    }

    private Location randomLocation() {
        return LOCATIONS.get(random.nextInt(LOCATIONS.size()));
    }

    private void populate() {
        int restaurantCount = random.nextInt(5, 11);

        for (int restaurantIndex = 0; restaurantIndex < restaurantCount; restaurantIndex++) {
            String restaurantName = "Restaurant-" + restaurantIndex;

            Restaurant restaurant = new Restaurant(restaurantName, randomRestaurantType(), randomLocation());

            addRestaurant(restaurant);

            int dishCount = random.nextInt(2, 6);

            for (int dishIndex = 0; dishIndex < dishCount; dishIndex++) {
                Dish dish = new Dish("Dish-" + restaurantIndex + "-" + dishIndex, random.nextInt(5, 26), "Generated dish");

                addDish(restaurantName, dish);
            }
        }
    }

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
}