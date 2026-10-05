package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.catalog.Dish;

import java.util.ArrayList;
import java.util.List;

public class OrderController {


    public OrderController(){}

    public Order createOrder(){
        return new Order();
    }


    private class Order{
        List<OrderItem> items;

        public Order(){
            items = new ArrayList<>();
        }

        public void addDish(Dish dish, int amount){
            items.add(new OrderItem(dish,amount));
        }
    }
}
