package fr.pns.teamc.steat.user;

import fr.pns.teamc.steat.other.Location;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class UserManager {

    private final List<UserFactory.UserProfile> users = new ArrayList<>();
    private final UserFactory factory;

    public UserManager() {
        factory = new UserFactory(this);
        populate();
    }

    public UserFactory factory(){
        return factory;
    }

    void addUser(UserFactory.UserProfile user) {
        users.add(user);
    }

    public Stream<UserFactory.UserProfile> getUsers() {
        return users.stream();
    }

    private void populate() {
        factory.createUser("Alice", new Location("Biot", "Route des Colles", 930));
        factory.createUser("Bob", new Location("Nice", "Avenue Valrose", 28));
        factory.createUser("Diana", new Location("Biot", "Route des Colles", 930));
        factory.createUser("Ethan", new Location("Nice", "Avenue Valrose", 28));
        factory.createUser("Gabriel", new Location("Antibes", "Boulevard Albert 1er", 12));
        factory.createUser("Hannah", new Location("Antibes", "Avenue Robert Soleau", 45));
        factory.createUser("Ivan", new Location("Antibes", "Chemin des Combes", 7));
    }
}
