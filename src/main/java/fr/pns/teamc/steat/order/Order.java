package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.other.Location;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class Order {

    private final List<OrderItem> items = new ArrayList<>();
    private final Restaurant restaurant;
    private final int previousOrderSameRestaurant;
    private LocalDateTime preparationTime;
    private LocalTime deliveryTime;
    private Location deliveryLocation;
    private boolean validated;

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

    public LocalTime getDeliveryTime() {
        return deliveryTime;
    }

    void setDeliveryTime(LocalTime deliveryTime) {
        if (deliveryTime == null) throw new IllegalArgumentException("Delivery time cannot be null");
        checkNotValidated();
        this.deliveryTime = deliveryTime;
    }

    public Location getDeliveryLocation() {
        return deliveryLocation;
    }

    void setDeliveryLocation(Location deliveryLocation) {
        if (deliveryLocation == null) throw new IllegalArgumentException("Delivery location cannot be null");
        checkNotValidated();
        this.deliveryLocation = deliveryLocation;
    }

    public boolean isValidated() {
        return validated;
    }

    void validate() {
        if (items.isEmpty()) throw new IllegalStateException("The order must contain at least one dish");
        if (deliveryTime == null) throw new IllegalStateException("A delivery time must be chosen before validation");
        if (deliveryLocation == null) throw new IllegalStateException("A delivery location must be chosen before validation");
        validated = true;
    }

    private void checkNotValidated() {
        if (validated) throw new IllegalStateException("The delivery details cannot be changed after validation");
    }
}
