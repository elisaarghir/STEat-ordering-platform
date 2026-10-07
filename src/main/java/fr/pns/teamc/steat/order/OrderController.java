package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.DeliveryService;

import java.util.ArrayList;
import java.util.List;

public class OrderController {

    private final App APP_INSTANCE;

    public OrderController(App appInstance){
        APP_INSTANCE = appInstance;
    }

    public Order createOrder(){
        return new Order();
    }


    public static class Order{
        private List<OrderItem> items;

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

    public void processOrder(Order order){
        if (order.getOrderItems().isEmpty()){
            System.out.println("The order is empty, please add an item.");
            return;
        }

        DeliveryService deliveryService = APP_INSTANCE.getDeliveryService();
        DeliveryInfos infos = deliveryService.askForDelivery();
    }
}
