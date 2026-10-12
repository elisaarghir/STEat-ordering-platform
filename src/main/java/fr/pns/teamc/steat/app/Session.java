package fr.pns.teamc.steat.app;

import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.order.Order;

import java.util.stream.Stream;

public class Session {
    private final App APP_INSTANCE;

    public Session(App appInstance){
        APP_INSTANCE = appInstance;
    }

    public Order order() {
        return APP_INSTANCE.getOrderController().createOrder();
    }

    public void completeOrder(Order order) {
        APP_INSTANCE.getOrderController().processOrder(order);
    }

    public Stream<Restaurant> getCatalog() {
        return APP_INSTANCE.getCatalogService().getRestaurants();
    }
}
