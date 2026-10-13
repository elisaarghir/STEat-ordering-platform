package fr.pns.teamc.steat.delivery;

import fr.pns.teamc.steat.other.Location;

import java.time.LocalTime;

public record DeliveryInfos(LocalTime time, Location location, String deliveryId) {

}
