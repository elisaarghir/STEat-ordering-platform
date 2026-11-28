package fr.pns.teamc.steat.user;

import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UserManagerTest {

    private UserManager userManager;
    private Location location;

    @BeforeEach
    void setUp() {
        userManager = new UserManager();
        location = new Location("Nice", "Avenue Valrose", 28);
    }

    @Test
    @Disabled
    void testAddUser() {
        // TODO: Same here, addUser has a package access, is the test necessary ?
        long usersBefore = userManager.getUsers().count();
        UserProfile user = userManager.factory().createUser("Julia", location);

        userManager.addUser(user);

        assertEquals(usersBefore + 1, userManager.getUsers().count());
        assertTrue(userManager.getUsers().anyMatch(u -> u == user));
    }

    @Test
    void notifiesBothChangeListenersWhenAUserIsCreated() {
        var notifications = new ArrayList<String>();
        userManager.addChangeListener(() -> notifications.add("first"));
        userManager.addChangeListener(() -> notifications.add("second"));

        userManager.factory().createUser("Julia", location);

        assertEquals(List.of("first", "second"), notifications);
    }

    @Test
    void initialUsersUseTheThreeLyonDeliveryPoints() {
        var points = new fr.pns.teamc.steat.delivery.ExternalDeliveryService().getDeliveryLocations();
        assertEquals(3, points.size());
        assertTrue(userManager.getUsers().allMatch(user -> points.contains(user.location())));
        assertEquals(45.784258, userManager.getUsers().filter(u -> u.name().equals("Alice"))
                .findFirst().orElseThrow().location().latitude());
    }

    @Test
    void testGetUsersCanBeCalledSeveralTimes() {
        assertEquals(userManager.getUsers().count(), userManager.getUsers().count());
    }

    @Test
    @Disabled
    void testManagersAreIndependent() {
        //TODO: check first todo
        UserManager otherManager = new UserManager();
        long otherUsersBefore = otherManager.getUsers().count();
        UserProfile user = userManager.factory().createUser("Julia", location);

        userManager.addUser(user);

        assertEquals(otherUsersBefore, otherManager.getUsers().count());
        assertFalse(otherManager.getUsers().anyMatch(u -> u == user));
    }
}
