package fr.pns.teamc.steat.user;

import fr.pns.teamc.steat.catalog.RestaurantInfos;
import fr.pns.teamc.steat.other.Location;

public interface UserProfile {
    String name();
    Location location();
    RestaurantInfos restaurantInfos();
}
