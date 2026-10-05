package fr.pns.teamc.steat.app;

import fr.pns.teamc.steat.catalog.Restaurant;

import java.util.stream.Stream;

public class Session {
    private final App APP_INSTANCE;

    public Session(App appInstance){
        APP_INSTANCE = appInstance;
    }

    public void order(){
        APP_INSTANCE.getOrderController().createOrder();
    }
    public Stream<Restaurant> getCatalog() {
        return APP_INSTANCE.getCatalogService().getRestaurants();
    }
}
