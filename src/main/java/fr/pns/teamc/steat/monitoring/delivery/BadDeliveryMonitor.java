package fr.pns.teamc.steat.monitoring.delivery;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.delivery.BadDeliveryEvent;
import fr.pns.teamc.steat.delivery.BadDeliveryEventListener;
import fr.pns.teamc.steat.delivery.DeliveryFailureStatus;

public class BadDeliveryMonitor implements BadDeliveryEventListener {

    private App app;
    private BadDeliveryStrategy strategy;

    public BadDeliveryMonitor(App appInstance){
        app = appInstance;
    }

    public void onBadDelivery(BadDeliveryEvent event){

        System.out.println("Could not complete the order.");
        switch (event.failureStatus()){
            case DeliveryFailureStatus.CANCELLED_BY_USER -> System.out.println("The client cancelled it.");
            case DeliveryFailureStatus.CANCELLED_BY_STAFF -> System.out.println("The restaurant's staff cancelled it.");
            case DeliveryFailureStatus.DELIVERY_POINT_UNREACHABLE ->
                    System.out.println("The delivery point is unreachable.");
            case DeliveryFailureStatus.CLIENT_NOT_FOUND ->
                    System.out.println("The client was not at the pickup location.");
        }

        setStrategy(event.failureStatus());
        strategy.apply(app);
    }

    private void setStrategy(DeliveryFailureStatus status){

        switch (status){
            case DeliveryFailureStatus.CLIENT_NOT_FOUND:
            case DeliveryFailureStatus.CANCELLED_BY_USER:
                strategy = new ClientRelatedStrategy();
                break;
            case DeliveryFailureStatus.CANCELLED_BY_STAFF:
                strategy = new DeliveryCancelledByStaffStrategy();
                break;
            case DeliveryFailureStatus.DELIVERY_POINT_UNREACHABLE:
                strategy = new DeliveryPointUnreachableStrategy();
                break;
        }
    }
}
