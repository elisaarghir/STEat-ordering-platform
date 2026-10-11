package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.delivery.DeliveryInfos;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class OrderSaver {
    private List<OrderInfos> orders;

    public OrderSaver(){
        orders = new ArrayList<>();
    }

    public Stream<OrderInfos> getOrders() {
        return orders.stream();
    }

    public void saveOrder(OrderController.Order order, DeliveryInfos deliveryInfos){
        OrderInfos orderInfos = new OrderInfos(deliveryInfos, order.getOrderItems());

        orders.add(orderInfos);
    }
}
