package fr.pns.teamc.steat.user;

import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserProfileTest {

    @Test
    void testUserProfileKeepsNameAndLocation() {
        Location location = new Location("Antibes", "Chemin des Combes", 7);
        UserManager.UserProfile user = new UserManager.UserProfile("Ivan", location);

        assertEquals("Ivan", user.name());
        assertEquals(location, user.location());
    }
}
