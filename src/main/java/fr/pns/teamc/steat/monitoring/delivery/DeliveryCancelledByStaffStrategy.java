package fr.pns.teamc.steat.monitoring.delivery;

import fr.pns.teamc.steat.app.App;

public class DeliveryCancelledByStaffStrategy implements BadDeliveryStrategy{
    @Override
    public void apply(App app) {
        System.out.println("You'll be fully refunded.");
        app.getPaymentService().askForRefund();
    }
}
