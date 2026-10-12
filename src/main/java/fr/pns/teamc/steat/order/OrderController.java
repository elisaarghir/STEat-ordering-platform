package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.delivery.DeliveryService;
import fr.pns.teamc.steat.payment.PaymentService;

public class OrderController {

    private final App APP_INSTANCE;


    public OrderController(App appInstance){
        APP_INSTANCE = appInstance;
    }

    public Order createOrder(){
        return new Order();
    }

    public void processOrder(Order order){
        if (order.getOrderItems().isEmpty()){
            System.out.println("The order is empty, please add an item.");
            return;
        }

        DeliveryService deliveryService = APP_INSTANCE.getDeliveryService();
        deliveryService.askForDelivery();

        PaymentService paymentService = APP_INSTANCE.getPaymentService();
        if (!paymentService.requestPayment()){
            System.out.println("The payment was refused, the order is not completed.");
            return;
        }
        System.out.println("The order is completed.");
    }
}
