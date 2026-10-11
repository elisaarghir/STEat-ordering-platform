package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.delivery.DeliveryInfos;

import java.util.List;

public record OrderInfos(DeliveryInfos deliveryInfos, List<OrderItem> kart) {
}
