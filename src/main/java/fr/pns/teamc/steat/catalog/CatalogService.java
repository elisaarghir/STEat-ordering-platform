package fr.pns.teamc.steat.catalog;

import fr.pns.teamc.steat.other.ChangeListener;
import fr.pns.teamc.steat.user.UserProfile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

public class CatalogService {

    private final Map<UUID, Restaurant> restaurants = new HashMap<>();
    private Catalog catalog;
    private final List<ChangeListener> changeListeners = new CopyOnWriteArrayList<>();

    public void addChangeListener(ChangeListener listener) {
        changeListeners.add(listener);
    }
    public void restore(List<Restaurant> values) {
        restaurants.clear();
        values.forEach(r -> restaurants.put(r.getId(), r));
        updateCatalog();
    }

    public CatalogService(boolean withInitialData) {
        if (withInitialData) for (var data : fr.pns.teamc.steat.persistence.JsonFile.readResource(
                "/initial/catalog.json", RestaurantInfos[].class)) {
            var restaurant = new Restaurant(data.id(), data.name(), data.restaurantType(), data.location());
            data.dishes().forEach(restaurant::addDish);
            restaurants.put(restaurant.getId(), restaurant);
        }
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
        changeListeners.forEach(ChangeListener::onChange);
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
        changeListeners.forEach(ChangeListener::onChange);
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
        changeListeners.forEach(ChangeListener::onChange);
    }
}
