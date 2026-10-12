package fr.pns.teamc.steat.app;

import fr.pns.teamc.steat.catalog.Catalog;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.user.UserProfile;

import java.util.stream.Stream;

public class AppRunner {

    private Session session;

    public AppRunner(){
        setup();
        init();
    }

    private void setup(){
        System.out.println("AppRunner -- setup");
        session = App.createSession();
    }

    private void init(){
        System.out.println("AppRunner -- init");
    }

    public void run(){
        Catalog catalog = session.getCatalog();
        System.out.println("AppRunner -- Running");
        UserProfile user = session.register("Phillipe Colet",new Location("Nice", "boulevard Carnot", 25));
        Restaurant restaurant = session.getRestaurant(catalog.byName("Le Gourmet").findFirst().orElseThrow().id());
        session.order(user, restaurant);

    }
}
