package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.catalog.Dish;

import java.util.ArrayList;
import java.util.List;

public class Order {

    private final List<OrderItem> items = new ArrayList<>();

    public void addDish(Dish dish, int amount) {
        items.add(new OrderItem(this, dish, amount));
    }

    public List<OrderItem> getOrderItems() {
        return List.copyOf(items);
    }
}
