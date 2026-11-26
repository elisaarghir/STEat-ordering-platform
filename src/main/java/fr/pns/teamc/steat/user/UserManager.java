package fr.pns.teamc.steat.user;

import fr.pns.teamc.steat.other.Location;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

public class UserManager {

    // MODIFIÉ : liste thread-safe (le serveur HTTP peut traiter plusieurs requêtes en parallèle)
    private final List<UserProfile> users = new CopyOnWriteArrayList<>();
    private final UserFactory factory;

    public UserManager() {
        factory = new UserFactory(this);
        populate();
    }

    public UserFactory factory(){
        return factory;
    }

    void addUser(UserProfile user) {
        users.add(user);
    }

    public Stream<UserProfile> getUsers() {
        return users.stream();
    }

    // AJOUT
    public Optional<UserProfile> findById(UUID id) {
        return users.stream().filter(u -> u.id().equals(id)).findFirst();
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