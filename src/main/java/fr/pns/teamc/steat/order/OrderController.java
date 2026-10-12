package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.DeliveryService;
import fr.pns.teamc.steat.payment.PaymentService;
import fr.pns.teamc.steat.user.UserProfile;

import javax.swing.plaf.TableHeaderUI;
import java.util.ArrayList;
import java.util.List;

public class OrderController {

    private final App APP_INSTANCE;
    private final OrderSaver orderSaver;


    public OrderController(App appInstance){
        APP_INSTANCE = appInstance;
        orderSaver = new OrderSaver();
    }

    public Order createOrder(UserProfile userProfile,Restaurant restaurant ){
        int previousOrderSameRestaurant = (int) orderSaver.getOrders(userProfile).filter(orderInfos -> orderInfos.restaurant().equals(restaurant)).count();
        return new Order(previousOrderSameRestaurant,restaurant);
    };

    /** Suggestions for an order; empty while no dish has been added. Never fails the order. */
    public List<Dish> getRecommendations(Order order){
        if (order.getOrderItems().isEmpty()){
            return List.of();
        }
        return APP_INSTANCE.getRecommendationStrategy().suggest(order);
    }

    public OrderSaver getOrderSaver(){
        return orderSaver;
    }


    public static class Order{
        private List<OrderItem> items;
        private Restaurant restaurant;
        private int previousOrderSameRestaurant;

        private Order(int previousOrderSameRestaurant,Restaurant restaurant){
            items = new ArrayList<>();
            this.restaurant = restaurant;
            this.previousOrderSameRestaurant = previousOrderSameRestaurant;
        }

        public void addDish(Dish dish, int amount){
            items.add(new OrderItem(dish,amount, restaurant,previousOrderSameRestaurant));
        }

        public Restaurant getRestaurant() {
            return restaurant;
        }

        public List<OrderItem> getOrderItems() {
            return List.copyOf(items);
        }
    }

    public void processOrder(UserProfile userProfile, Order order){
        if (order.getOrderItems().isEmpty()){
            System.out.println("The order is empty, please add an item.");
            return;
        }

        DeliveryService deliveryService = APP_INSTANCE.getDeliveryService();
        DeliveryInfos infos = deliveryService.askForDelivery();

        PaymentService paymentService = APP_INSTANCE.getPaymentService();
        if (!paymentService.requestPayment()){
            System.out.println("The payment was refused, the order is not completed.");
            return;
        }
        System.out.println("The order is completed.");
        getOrderSaver().saveOrder(order, infos, userProfile);
        deliveryService.completeDelivery(infos);
    }
}