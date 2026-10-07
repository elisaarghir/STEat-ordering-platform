package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.DeliveryService;
import fr.pns.teamc.steat.payment.PaymentService;

import javax.swing.plaf.TableHeaderUI;
import java.util.ArrayList;
import java.util.List;

public class OrderController {

    private final App APP_INSTANCE;


    public OrderController(App appInstance){
        APP_INSTANCE = appInstance;
    }

    public Order createOrder(){
        new PaymentService();
        return new Order();
    }


    public static class Order{
        private List<OrderItem> items;

        private Order(){
            items = new ArrayList<>();
        }

        public void addDish(Dish dish, int amount){
            items.add(new OrderItem(dish,amount));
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

        PaymentService paymentService = APP_INSTANCE.getPaymentService();
        if (!paymentService.requestPayment()){
            System.out.println("The payment was refused, the order is not completed.");
            return;
        }
        System.out.println("The order is completed.");
    }
}
