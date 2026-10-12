package fr.pns.teamc.steat.catalog;

import fr.pns.teamc.steat.other.Location;

import java.util.List;

public record RestaurantInfos(String name, RestaurantType restaurantType, Location location, List<Dish> dishes) {
    public static RestaurantInfos from(Restaurant restaurant) {
        return new RestaurantInfos(
                restaurant.getName(),
                restaurant.getRestaurantType(),
                restaurant.getLocation(),
                restaurant.getDishes().toList()
        );
    }
}
