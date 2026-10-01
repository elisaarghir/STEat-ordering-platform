package fr.pns.teamc.steat.app;

import fr.pns.teamc.steat.order.OrderController;

public class App {

    private final String VERSION = "0.1";
    private OrderController orderController;

    private App(){
        orderController = new OrderController();
    }

    public OrderController getOrderController(){
        return orderController;
    }

    private static class AppHolder {
        private static final App INSTANCE = new App();
    }

    public String getVersion(){
        return VERSION;
    }

    public static Session createSession(){
        return new Session(AppHolder.INSTANCE);
    }
}
