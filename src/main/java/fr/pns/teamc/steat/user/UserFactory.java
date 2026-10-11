package fr.pns.teamc.steat.user;

import fr.pns.teamc.steat.other.Location;

public final class UserFactory {

    private final UserManager manager;

    UserFactory(UserManager manager) {
        this.manager = manager;
    }

    public UserProfile createUser(String name, Location location) {
        UserProfile user = new UserProfileImpl(name, location);
        manager.addUser(user);
        return user;
    }

    public interface UserProfile {
        String name();
        Location location();
    }

    private record UserProfileImpl(String name, Location location) implements UserProfile {}
}
