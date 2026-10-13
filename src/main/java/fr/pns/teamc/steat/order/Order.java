package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Order {

    private final List<OrderItem> items = new ArrayList<>();
    private final Restaurant restaurant;
    private final int previousOrderSameRestaurant;
    private LocalDateTime preparationTime;

    public Order(Restaurant restaurant) {
        this(0, restaurant);
    }

    Order(int previousOrderSameRestaurant, Restaurant restaurant) {
        if (restaurant == null) throw new IllegalArgumentException("Restaurant cannot be null");
        if (previousOrderSameRestaurant < 0) throw new IllegalArgumentException("Previous order count cannot be negative");
        this.restaurant = restaurant;
        this.previousOrderSameRestaurant = previousOrderSameRestaurant;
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

    int getPreviousOrderSameRestaurant() {
        return previousOrderSameRestaurant;
    }

    public LocalDateTime getPreparationTime() {
        return preparationTime;
    }

    void setPreparationTime(LocalDateTime preparationTime) {
        if (preparationTime == null) throw new IllegalArgumentException("Preparation time cannot be null");
        this.preparationTime = preparationTime;
    }
}
