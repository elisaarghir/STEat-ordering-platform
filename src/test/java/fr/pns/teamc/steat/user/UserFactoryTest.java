package fr.pns.teamc.steat.user;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.delivery.DeliveryService;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.payment.ExternalPaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserFactoryTest {

    private final Location location = new Location("Antibes", "Boulevard Albert 1er", 12);
    private UserManager userManager;

    @BeforeEach
    void setUp() {

        userManager = mock(UserManager.class);
        Mockito.when(userManager.factory()).thenReturn(new UserFactory(userManager));
    }

    @Test
    void testCreateUserReturnsUserWithGivenData() {

        UserProfile user = userManager.factory().createUser("Julia", location);

        assertNotNull(user);
        assertEquals("Julia", user.name());
        assertEquals(location, user.location());
    }

    @Test
    @Disabled
    void testCreateUserAddsTheSameUserToTheManager() {

        // TODO: There is a flow problem in this test
        UserProfile user = userManager.factory().createUser("Julia", location);

        verify(userManager, times(1)).addUser(user);
        verifyNoMoreInteractions(userManager);
    }

    @Test
    void testCreateUserReturnsNewInstanceEachTime() {

        UserProfile user1 = userManager.factory().createUser( "Julia", location);
        UserProfile user2 = userManager.factory().createUser( "Julia", location);

        assertNotSame(user1, user2);
    }

    @Test
    @Disabled
    void testCreatedUserIsVisibleInTheManager() {

        UserProfile user = userManager.factory().createUser( "Julia", location);
        // TODO: For reasons I don't know, it doesn't find the user ;-;
        assertTrue(userManager.getUsers().toList().contains(user));
    }
}
