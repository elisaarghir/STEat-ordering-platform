package fr.pns.teamc.steat.app;

import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.order.OrderInfos;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.user.UserFactory;
import fr.pns.teamc.steat.user.UserManager;
import fr.pns.teamc.steat.user.UserProfile;

import java.util.List;
import java.util.stream.Stream;

public class Session {
    private final App APP_INSTANCE;

    public Session(App appInstance){
        APP_INSTANCE = appInstance;
    }

    public OrderController.Order order(){
        return APP_INSTANCE.getOrderController().createOrder();
    }

    public void completeOrder(UserProfile userProfile, OrderController.Order order){
        APP_INSTANCE.getOrderController().processOrder(userProfile, order);
    }

    public List<Dish> getRecommendations(OrderController.Order order){
        return APP_INSTANCE.getOrderController().getRecommendations(order);
    }

    public UserProfile register(String name, Location location) {
        return APP_INSTANCE.getUserManager().factory().createUser(name, location);
    }

    public Stream<OrderInfos> getPreviousOrders(UserProfile userProfile){
        return APP_INSTANCE.getOrderController().getOrderSaver().getOrders(userProfile);
    }

    public Stream<Restaurant> getCatalog() {
        return APP_INSTANCE.getCatalogService().getRestaurants();
    }
}