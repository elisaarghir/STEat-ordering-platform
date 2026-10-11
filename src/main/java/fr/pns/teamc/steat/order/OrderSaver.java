package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.user.UserProfile;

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

    public void saveOrder(OrderController.Order order, DeliveryInfos deliveryInfos, UserProfile userProfile){
        OrderInfos orderInfos = new OrderInfos(deliveryInfos, order.getOrderItems(), userProfile);

        orders.add(orderInfos);
    }
}
