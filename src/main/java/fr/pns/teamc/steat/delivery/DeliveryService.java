package fr.pns.teamc.steat.delivery;

public interface DeliveryService {
    DeliveryInfos askForDelivery();
    void addDeliveryListener(DeliveryEventListener listener);
    void addBadDeliveryListener(BadDeliveryEventListener listener);
    DeliveryEvent completeDelivery(DeliveryInfos infos);
}
