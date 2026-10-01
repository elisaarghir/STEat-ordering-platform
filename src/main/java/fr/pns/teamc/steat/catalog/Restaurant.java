package fr.pns.teamc.steat.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class Restaurant {

    public String name;
    private final List<Dish> dishes = new ArrayList<>();

    public Restaurant(String name) {
        this.name = name;
    }

    public Dish getDish(String dishName) {
        return dishes.stream()
                .filter(dish -> dish.getName().equals(dishName))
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
