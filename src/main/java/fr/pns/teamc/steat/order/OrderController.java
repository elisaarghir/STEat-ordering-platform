package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;

import java.util.ArrayList;
import java.util.List;

public class OrderController {


    public OrderController(){}

    public Order createOrder(){
        return new Order();
    }


    public static class Order{
        List<OrderItem> items;

        private Order(){
            items = new ArrayList<>();
        }

        public void addDish(Dish dish, int amount, Restaurant restaurant){
            items.add(new OrderItem(dish,amount, restaurant));
        }

        public List<OrderItem> getOrderItems() {
            return List.copyOf(items);
        }
    }
}
