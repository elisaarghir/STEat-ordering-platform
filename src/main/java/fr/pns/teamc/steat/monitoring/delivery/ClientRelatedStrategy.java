package fr.pns.teamc.steat.monitoring.delivery;

import fr.pns.teamc.steat.app.App;

public class ClientRelatedStrategy implements BadDeliveryStrategy {

    public void apply(App app){
        System.out.println("Refund is not possible.");
    }
}
