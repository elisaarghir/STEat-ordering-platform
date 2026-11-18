package fr.pns.teamc.steat.user;

import fr.pns.teamc.steat.catalog.RestaurantInfos;
import fr.pns.teamc.steat.other.Location;

import java.util.UUID;

public final class UserFactory {

    private final UserManager manager;

    UserFactory(UserManager manager) {
        this.manager = manager;
    }

    public UserProfile createUser(String name, Location location){
        return createUser(name,location,null);
    }
    public UserProfile createStaff(String name, Location location, RestaurantInfos restaurantInfos){
        return createUser(name,location,restaurantInfos);
    }

    private UserProfile createUser(String name, Location location, RestaurantInfos restaurantInfos) {
        // MODIFIÉ : l'UUID est généré à la création
        UserProfile user = new UserProfileImpl(UUID.randomUUID(), name, location, restaurantInfos);
        manager.addUser(user);
        return user;
    }

    // MODIFIÉ : ajout du composant "id" en premier
    private record UserProfileImpl(UUID id, String name, Location location, RestaurantInfos restaurantInfos) implements UserProfile {}
}