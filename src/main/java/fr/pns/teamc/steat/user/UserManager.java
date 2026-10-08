package fr.pns.teamc.steat.user;

import fr.pns.teamc.steat.other.Location;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class UserManager {

    private final List<UserProfile> users = new ArrayList<>();

    public UserManager() {
        populate();
    }

    public void addUser(UserProfile user) {
        users.add(user);
    }

    public Stream<UserProfile> getUsers() {
        return users.stream();
    }

    private void populate() {
        addUser(new UserProfile("Alice", new Location("Biot", "Route des Colles", 930)));
        addUser(new UserProfile("Bob", new Location("Nice", "Avenue Valrose", 28)));
        addUser(new UserProfile("Diana", new Location("Biot", "Route des Colles", 930)));
        addUser(new UserProfile("Ethan", new Location("Nice", "Avenue Valrose", 28)));
        addUser(new UserProfile("Gabriel", new Location("Antibes", "Boulevard Albert 1er", 12)));
        addUser(new UserProfile("Hannah", new Location("Antibes", "Avenue Robert Soleau", 45)));
        addUser(new UserProfile("Ivan", new Location("Antibes", "Chemin des Combes", 7)));
    }

    public static class UserFactory {
        public static UserProfile createUser(UserManager userManager, String name, Location location) {
            UserProfile user = new UserProfile(name, location);
            userManager.addUser(user);
            return user;
        }
    }
}
