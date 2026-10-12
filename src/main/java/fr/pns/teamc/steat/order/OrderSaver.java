package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.delivery.DeliveryEvent;
import fr.pns.teamc.steat.delivery.DeliveryEventListener;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.DeliveryStatus;
import fr.pns.teamc.steat.delivery.DeliveryStatus;
import fr.pns.teamc.steat.user.UserProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class OrderSaver implements DeliveryEventListener {
    private List<OrderInfos> orders;

    public OrderSaver(){
        orders = new ArrayList<>();
    }

    public Stream<OrderInfos> getOrders(UserProfile userProfile) {

        return orders.stream().filter(o -> o.userProfile().equals(userProfile));
    }

    public void saveOrder(OrderController.Order order, DeliveryInfos deliveryInfos, UserProfile userProfile){
        OrderInfos orderInfos = new OrderInfos(deliveryInfos, order.getOrderItems(), userProfile, order.getRestaurant(), DeliveryStatus.PENDING);

        orders.add(orderInfos);
    }

    public void onDeliveryUpdate(DeliveryEvent event) {
        updateDeliveryStatus(event);
    }

    public void onDeliveryFailure(DeliveryEvent event) {
        updateDeliveryStatus(event);
    }

    private void updateDeliveryStatus(DeliveryEvent event) {
        String deliveryId = event.infos().deliveryId();
        for (int i = 0; i < orders.size(); i++) {
            OrderInfos orderInfos = orders.get(i);
            if (orderInfos.deliveryInfos().deliveryId().equals(deliveryId)) {
                orders.set(i, orderInfos.withDeliveryStatus(event.status()));
            }
        }
    }
}
