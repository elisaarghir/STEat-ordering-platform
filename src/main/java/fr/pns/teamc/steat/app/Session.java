package fr.pns.teamc.steat.app;

import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.user.UserManager;
import fr.pns.teamc.steat.user.UserProfile;

import java.util.stream.Stream;

public class Session {
    private final App APP_INSTANCE;

    public Session(App appInstance){
        APP_INSTANCE = appInstance;
    }

    public OrderController.Order order(){
        return APP_INSTANCE.getOrderController().createOrder();
    }

    public void completeOrder(OrderController.Order order){
        APP_INSTANCE.getOrderController().processOrder(order);
    }

    public UserProfile register(String name, Location location) {
        return UserManager.UserFactory.createUser(APP_INSTANCE.getUserManager(), name, location);
    }

    public Stream<Restaurant> getCatalog() {
        return APP_INSTANCE.getCatalogService().getRestaurants();
    }
}
