package fr.pns.teamc.steat.user;

import fr.pns.teamc.steat.catalog.RestaurantInfos;
import fr.pns.teamc.steat.other.Location;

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
        UserProfile user = new UserProfileImpl(name, location,restaurantInfos);
        manager.addUser(user);
        return user;
    }

    private record UserProfileImpl(String name, Location location,RestaurantInfos restaurantInfos) implements UserProfile {}
}
