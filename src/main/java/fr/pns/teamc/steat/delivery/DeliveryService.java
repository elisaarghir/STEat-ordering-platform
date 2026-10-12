package fr.pns.teamc.steat.delivery;

public interface DeliveryService {
    DeliveryInfos askForDelivery();
    void addListener(DeliveryEventListener listener);
    DeliveryEvent completeDelivery(DeliveryInfos infos);
}
