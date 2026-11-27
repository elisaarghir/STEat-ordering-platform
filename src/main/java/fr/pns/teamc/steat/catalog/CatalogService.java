package fr.pns.teamc.steat.catalog;

import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.user.UserProfile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

public class CatalogService {

    private final Map<UUID, Restaurant> restaurants = new HashMap<>();
    private Catalog catalog;

    public CatalogService(boolean toPopulate){
        if (toPopulate)
            populate();
    }

    private void populate() {
        // 1. Create sample restaurants

        Restaurant restaurant1 = new Restaurant("Pasta Palace", new Location(
                "Caluire-et-Cuire", "Rue Pasteur", 0, 45.790296, 4.841807
        ));

        Restaurant restaurant2 = new Restaurant("Burger Kung", new Location(
                "Lyon", "Avenue Leclerc", 0, 45.744016, 4.829962
        ));

        Restaurant restaurant3 = new Restaurant("Falafel", new Location(
                "Caluire-et-Cuire", "Rue Abbé Lemire", 0, 45.787994, 4.846837
        ));

        restaurant1.addDish(new Dish("Spaghetti Carbonara", 12, "Classic Italian pasta with creamy sauce", 15, DishCategory.MAIN));
        restaurant1.addDish(new Dish("Tiramisu", 6, "Traditional homemade Italian dessert", 10, DishCategory.DESSERT));

        restaurant2.addDish(new Dish("Cheeseburger", 10, "Juicy beef patty with melted cheddar", 12, DishCategory.MAIN));
        restaurant2.addDish(new Dish("French Fries", 4, "Crispy golden fries with sea salt", 5, DishCategory.OTHER));

        restaurant3.addDish(new Dish(
                "Falafel Sandwich",
                7,
                "Traditional pita filled with falafel balls, hummus, lettuce, tomato, and tahini",
                5,
                DishCategory.MAIN
        ));

        restaurant3.addDish(new Dish(
                "Falafel Plate",
                11,
                "Servings of falafel with hummus, tabbouleh salad, warm pita bread, and sauce",
                7,
                DishCategory.MAIN
        ));

        restaurant3.addDish(new Dish(
                "Lemon juice",
                3,
                "Refreshing cold lemon juice",
                1,
                DishCategory.DRINK
        ));

        addRestaurant(restaurant1);
        addRestaurant(restaurant2);
        addRestaurant(restaurant3);

        updateCatalog();
    }

    public void addRestaurant(Restaurant restaurant) {
        restaurants.put(restaurant.getId(), restaurant);
        updateCatalog();
    }

    public Restaurant getRestaurant(UUID id) {
        Restaurant restaurant = restaurants.get(id);
        if (restaurant == null) {
            throw new IllegalArgumentException("Unknown restaurant with id: " + id);
        }
        return restaurant;
    }

    public Restaurant getRestaurant(String name) {
        return restaurants.values().stream()
                .filter(restaurant -> restaurant.getName().equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown restaurant: " + name));
    }

    public Catalog getCatalog(){
        return this.catalog;
    }

    public void addDish(UserProfile staff, Dish dish) {
        RestaurantInfos infos = staff.restaurantInfos();
        if (infos == null) {
            throw new SecurityException("Only restaurant staff can add dishes");
        }
        Restaurant restaurant = getRestaurant(infos.id());
        restaurant.addDish(dish);
        updateCatalog();
    }

    public void updateDish(UserProfile staff, String dishName, Dish updatedDish) {
        RestaurantInfos infos = staff.restaurantInfos();
        if (infos == null) {
            throw new SecurityException("Only restaurant staff can update dishes");
        }
        Restaurant restaurant = getRestaurant(infos.id());
        if (restaurant.getDish(dishName) == null) {
            throw new IllegalArgumentException("Dish not found: " + dishName);
        }
        restaurant.removeDish(dishName);
        restaurant.addDish(updatedDish);
        updateCatalog();
    }

    public void removeDish(UserProfile staff, String dishName) {
        RestaurantInfos infos = staff.restaurantInfos();
        if (infos == null) {
            throw new SecurityException("Only restaurant staff can remove dishes");
        }
        Restaurant restaurant = getRestaurant(infos.id());
        if (!restaurant.removeDish(dishName)) {
            throw new IllegalArgumentException("Dish not found: " + dishName);
        }
        updateCatalog();
    }

    public Stream<Restaurant> getRestaurants() {
        return restaurants.values().stream();
    }

    private void updateCatalog(){
        this.catalog = new Catalog(restaurants.values().stream().map(RestaurantInfos::from));
    }


    public void addDiscount(UserProfile staff, int amount){
        RestaurantInfos infos = staff.restaurantInfos();
        if (infos == null) {
            throw new SecurityException("Only restaurant staff can add a discount dishes");
        }
        Restaurant restaurant = restaurants.get(infos.id());
        if (restaurant == null) {
            throw new IllegalArgumentException("This restaurant doesn't exist");
        }
        restaurant.addDiscount(amount);
    }

    public void addLoyaltyDiscount(UserProfile staff, int amount, int nbPreviousOrder){
        RestaurantInfos infos = staff.restaurantInfos();
        if (infos == null) {
            throw new SecurityException("Only restaurant staff can add a discount dishes");
        }
        Restaurant restaurant = restaurants.get(infos.id());
        if (restaurant == null) {
            throw new IllegalArgumentException("This restaurant doesn't exist");
        }
        restaurant.addLoyaltyDiscount(amount,nbPreviousOrder);
    }
}
