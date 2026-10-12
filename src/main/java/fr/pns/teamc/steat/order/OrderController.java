package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.delivery.DeliveryService;
import fr.pns.teamc.steat.payment.PaymentService;

import java.time.LocalDateTime;

public class OrderController {

    private final App APP_INSTANCE;


    public OrderController(App appInstance){
        APP_INSTANCE = appInstance;
    }

    public Order createOrder(Restaurant restaurant){
        return new Order(restaurant);
    }

    public void processOrder(Order order){
        processOrder(order, LocalDateTime.now());
    }

    public void processOrder(Order order, LocalDateTime evaluationTime){
        if (order == null) throw new IllegalArgumentException("Order cannot be null");
        if (evaluationTime == null) throw new IllegalArgumentException("Evaluation time cannot be null");
        if (order.getOrderItems().isEmpty()){
            System.out.println("The order is empty, please add an item.");
            return;
        }

        Restaurant restaurant = order.getRestaurant();
        restaurant.getPreparationTime(order, evaluationTime);

        DeliveryService deliveryService = APP_INSTANCE.getDeliveryService();
        deliveryService.askForDelivery();

        PaymentService paymentService = APP_INSTANCE.getPaymentService();
        if (!paymentService.requestPayment()){
            System.out.println("The payment was refused, the order is not completed.");
            return;
        }

        LocalDateTime preparationTime = restaurant.reservePreparation(order, evaluationTime);
        order.setPreparationTime(preparationTime);
        System.out.println("The order is completed.");
    }
}
