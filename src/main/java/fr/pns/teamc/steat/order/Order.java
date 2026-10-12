package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Order {

    private final List<OrderItem> items = new ArrayList<>();
    private final Restaurant restaurant;
    private LocalDateTime preparationTime;

    public Order(Restaurant restaurant) {
        if (restaurant == null) throw new IllegalArgumentException("Restaurant cannot be null");
        this.restaurant = restaurant;
    }

    public void addDish(Dish dish, int amount) {
        items.add(new OrderItem(this, dish, amount));
    }

    public List<OrderItem> getOrderItems() {
        return List.copyOf(items);
    }

    public Restaurant getRestaurant() {
        return restaurant;
    }

    public LocalDateTime getPreparationTime() {
        return preparationTime;
    }

    void setPreparationTime(LocalDateTime preparationTime) {
        if (preparationTime == null) throw new IllegalArgumentException("Preparation time cannot be null");
        this.preparationTime = preparationTime;
    }
}
