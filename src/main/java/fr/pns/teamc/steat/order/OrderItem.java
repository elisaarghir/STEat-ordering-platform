package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;

public class OrderItem {
    private final Dish dish;
    private final int amount;

    public int getTotalPrice() {
        return totalPrice;
    }

    public int getAmount() {
        return amount;
    }

    public Restaurant getRestaurant() {
        return restaurant;
    }

    private final Restaurant restaurant;
    private final int totalPrice;

    public OrderItem(Dish dish, int amount, Restaurant restaurant){
        this.dish = dish;
        this.amount = amount;
        this.restaurant = restaurant;
        this.totalPrice = computePrice();
    }

    private int computePrice(){
        return dish.cost()*amount*(100-restaurant.getDiscount())/100;
    }

    public Dish getDish() {
        return dish;
    }
}

