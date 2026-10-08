package fr.pns.teamc.steat.user;

import fr.pns.teamc.steat.other.Location;

public class UserProfile {

    private final String name;
    private final Location location;

    public UserProfile(String name, Location location) {
        this.name = name;
        this.location = location;
    }

    public String getName() {
        return name;
    }

    public Location getLocation() {
        return location;
    }
}
