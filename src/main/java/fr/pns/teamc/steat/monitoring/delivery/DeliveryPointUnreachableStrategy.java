package fr.pns.teamc.steat.monitoring.delivery;

import fr.pns.teamc.steat.app.App;

public class DeliveryPointUnreachableStrategy implements BadDeliveryStrategy{


    @Override
    public void apply(App app) {
        System.out.println("You can ask for a full refund or another pickup location, without extra fees.");
    }
}
