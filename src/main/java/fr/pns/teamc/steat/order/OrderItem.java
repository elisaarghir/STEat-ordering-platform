package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.catalog.Dish;

public record OrderItem(Order order, Dish dish, int amount) {
    public OrderItem {
        if (order == null) throw new IllegalArgumentException("Order cannot be null");
        if (dish == null) throw new IllegalArgumentException("Dish cannot be null");
        if (amount <= 0) throw new IllegalArgumentException("Amount must be strictly positive");
    }
}
