package fr.pns.teamc.steat.app;

import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.delivery.DeliveryService;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.payment.ExternalPaymentService;
import fr.pns.teamc.steat.payment.PaymentService;
import fr.pns.teamc.steat.user.UserManager;

public class App {

    private final static String VERSION = "0.1";
    private final OrderController orderController;
    private final CatalogService catalogService;
    private final DeliveryService deliveryService;
    private final PaymentService paymentService;
    private final UserManager userManager;

    private App(){
        orderController = new OrderController(AppHolder.INSTANCE);
        catalogService = new CatalogService();
        deliveryService = new ExternalDeliveryService();
        paymentService = new ExternalPaymentService();
        userManager = new UserManager();
        deliveryService.addListener(orderController.getOrderSaver());
    }

    public OrderController getOrderController(){
        return orderController;
    }
    public CatalogService getCatalogService(){return catalogService;}
    public DeliveryService getDeliveryService(){return deliveryService;}
    public PaymentService getPaymentService(){return paymentService;}
    public UserManager getUserManager(){return userManager;}

    private static class AppHolder {
        private static final App INSTANCE = new App();
    }

    public static String getVersion(){
        return VERSION;
    }

    public static Session createSession(){
        return new Session(AppHolder.INSTANCE);
    }
}
