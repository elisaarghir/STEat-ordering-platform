package fr.pns.teamc.steat.app;

import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.user.UserManager;
import fr.pns.teamc.steat.user.UserProfile;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SessionTest {

    @Test
    void testOrder() {
        Session session = App.createSession();

        assertNotNull(session);
        assertInstanceOf(OrderController.Order.class, session.order());
    }

    // US4 – completeOrder sends the same order to the OrderController
    @Test
    void testCompleteOrderCallsProcessOrder() {
        App app = mock(App.class);
        OrderController orderController = mock(OrderController.class);
        when(app.getOrderController()).thenReturn(orderController);

        OrderController.Order order = new OrderController(app).createOrder();
        Session session = new Session(app);

        session.completeOrder(order);

        verify(orderController, times(1)).processOrder(order);
    }

    @Test
    @Disabled
    void testRegisterAddsUserToTheUserManagerOfApp() {
        App app = mock(App.class);
        UserManager userManager = mock(UserManager.class);
        when(app.getUserManager()).thenReturn(userManager);
        Location location = new Location("Antibes", "Avenue Robert Soleau", 45);

        Session session = new Session(app);
        UserProfile user = session.register("Julia", location);

        assertEquals("Julia", user.name());
        assertEquals(location, user.location());
        verify(app, times(1)).getUserManager();
        // verify(userManager, times(1)).addUser(user);
        // TODO: UserManager.addUser has a package only visibility because of the security fix
    }
}
