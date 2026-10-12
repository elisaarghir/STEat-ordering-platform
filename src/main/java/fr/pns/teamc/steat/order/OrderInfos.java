package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.user.UserProfile;

import java.util.List;

public record OrderInfos(DeliveryInfos deliveryInfos, List<OrderItem> kart, UserProfile userProfile, Restaurant restaurant) {
}
