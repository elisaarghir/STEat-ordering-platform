package fr.pns.teamc.steat.app;

import fr.pns.teamc.steat.catalog.Catalog;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.user.UserProfile;

import java.util.stream.Stream;

public class AppRunner {

    private Session session;
    private UserProfile userProfile;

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
        userProfile = session.register("Philippe Collet", new Location(
                "Nice", "route de Docker", 1235
        ));
    }

    public void run(){
        Catalog catalog = session.getCatalog();
        if (catalog == null){
            System.out.println("what");
        }
    }
}
