package fr.pns.teamc.steat.user;

import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserFactoryTest {

    private final Location location = new Location("Antibes", "Boulevard Albert 1er", 12);

    @Test
    void testCreateUserReturnsUserWithGivenData() {
        UserManager userManager = mock(UserManager.class);

        UserManager.UserProfile user = UserManager.UserFactory.createUser(userManager, "Julia", location);

        assertNotNull(user);
        assertEquals("Julia", user.name());
        assertEquals(location, user.location());
    }

    @Test
    void testCreateUserAddsTheSameUserToTheManager() {
        UserManager userManager = mock(UserManager.class);

        UserManager.UserProfile user = UserManager.UserFactory.createUser(userManager, "Julia", location);

        verify(userManager, times(1)).addUser(user);
        verifyNoMoreInteractions(userManager);
    }

    @Test
    void testCreateUserReturnsNewInstanceEachTime() {
        UserManager userManager = mock(UserManager.class);

        UserManager.UserProfile user1 = UserManager.UserFactory.createUser(userManager, "Julia", location);
        UserManager.UserProfile user2 = UserManager.UserFactory.createUser(userManager, "Julia", location);

        assertNotSame(user1, user2);
    }

    @Test
    void testCreatedUserIsVisibleInTheManager() {
        UserManager userManager = new UserManager();

        UserManager.UserProfile user = UserManager.UserFactory.createUser(userManager, "Julia", location);

        assertTrue(userManager.getUsers().anyMatch(u -> u == user));
    }
}
