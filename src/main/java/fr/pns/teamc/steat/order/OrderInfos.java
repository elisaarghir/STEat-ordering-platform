package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.DeliveryStatus;
import fr.pns.teamc.steat.user.UserProfile;

import java.util.List;

public record OrderInfos(DeliveryInfos deliveryInfos,
                         List<OrderItem> kart,
                         UserProfile userProfile,
                         Restaurant restaurant,
                         DeliveryStatus deliveryStatus,
                         OrderTiming timing) {
    public OrderInfos(DeliveryInfos deliveryInfos, List<OrderItem> kart, UserProfile userProfile,
                      Restaurant restaurant, DeliveryStatus deliveryStatus) {
        this(deliveryInfos, kart, userProfile, restaurant, deliveryStatus, null);
    }

    public OrderInfos withDeliveryStatus(DeliveryStatus newStatus) {
        return new OrderInfos(deliveryInfos, kart, userProfile, restaurant, newStatus, timing);
    }

    public OrderInfos withTiming(OrderTiming timing) {
        var infos = new DeliveryInfos(timing.estimatedArrivalAt().atZone(java.time.ZoneId.systemDefault()).toLocalTime(),
                deliveryInfos.location(), deliveryInfos.deliveryId());
        return new OrderInfos(infos, kart, userProfile, restaurant, deliveryStatus, timing);
    }
}
