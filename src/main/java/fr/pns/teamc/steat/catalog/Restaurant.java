package fr.pns.teamc.steat.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class Restaurant {

    public String name;
    private final RestaurantType restaurantType;
    private final List<Dish> dishes = new ArrayList<>();

    public Restaurant(String name, RestaurantType restaurantType) {
        this.name = name;
        this.restaurantType = restaurantType;
    }

    public Restaurant(String name){
        this(name, RestaurantType.RESTAURANT);
    }

    public RestaurantType getRestaurantType(){
        return restaurantType;
    }

    public Dish getDish(String dishName) {
        return dishes.stream()
                .filter(dish -> dish.name().equals(dishName))
                .findFirst()
                .orElse(null);
    }
    public Object getName() {
        return name;
    }

    public Stream<Dish> getDishes(){
        return dishes.stream();
    }

    public void addDish(Dish dish) {
        dishes.add(dish);
    }


}
