package fr.pns.teamc.steat.stepDefs.backend;

import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.order.OrderController;

import java.time.LocalDateTime;
import java.time.LocalTime;

final class OrderValidation {

    static final LocalDateTime ORDER_TIME = LocalDateTime.of(2026, 11, 2, 11, 0);

    private OrderValidation() {
    }

    static void chooseDeliveryAndValidate(OrderController orderController, Order order) {
        chooseDeliveryAndValidate(orderController, order, ORDER_TIME);
    }

    static void chooseDeliveryAndValidate(OrderController orderController, Order order, LocalDateTime evaluationTime) {
        orderController.chooseDeliveryLocation(order, orderController.getDeliveryLocations().get(0));
        LocalTime deliveryTime = orderController.getAvailableDeliveryTimes(order, evaluationTime).get(0);
        orderController.chooseDeliveryTime(order, deliveryTime, evaluationTime);
        orderController.validateOrder(order);
    }
}
