package fr.pns.teamc.steat.app;

import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.catalog.RestaurantType;
import fr.pns.teamc.steat.delivery.DeliveryService;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.order.OrderSaver;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.payment.ExternalPaymentService;
import fr.pns.teamc.steat.user.UserManager;
import fr.pns.teamc.steat.user.UserProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SessionTest {

    private App app;
    private UserProfile userProfile;
    private OrderController orderController;
    private Restaurant restaurant;

    @BeforeEach
    void setUp() {

        app = Mockito.mock(App.class);
        DeliveryService deliveryService = new ExternalDeliveryService();

        Mockito.when(app.getDeliveryService()).thenReturn(deliveryService);
        Mockito.when(app.getPaymentService()).thenReturn(new ExternalPaymentService());
        orderController = mock(OrderController.class);
        when(orderController.getOrderSaver()).thenReturn(new OrderSaver());
        when(app.getOrderController()).thenReturn(orderController);

        UserManager userManager = new UserManager();
        Mockito.when(app.getUserManager()).thenReturn(userManager);

        userProfile = userManager.factory().createUser("Philippe Collet", new Location("Nice", "route très chelou", 34));

        restaurant = new Restaurant("Les choix d'Anna", RestaurantType.RESTAURANT, new Location("Nice","Boulevard Carnot",23));

    }

    @Test
    void testOrder() {
        Session session = App.createSession();

        assertNotNull(session);
        assertInstanceOf(OrderController.Order.class, session.order(userProfile,restaurant));
    }


    // US4 – completeOrder sends the same order to the OrderController
    @Test
    @Disabled
    void testCompleteOrderCallsProcessOrder() {
        // TODO: There is a mockito issue
        Session session = App.createSession();
        OrderController.Order order = session.order(userProfile, restaurant);

        session.completeOrder(userProfile, order);

        verify(orderController, times(1)).processOrder(userProfile, order);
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

    // Session.getRecommendations is delegated to the OrderController
    @Test
    void testGetRecommendationsDelegatesToOrderController() {
        OrderController.Order order = mock(OrderController.Order.class);
        Dish dish = new Dish("Cola", 3, "Soft drink");
        when(orderController.getRecommendations(order)).thenReturn(java.util.List.of(dish));

        assertEquals(java.util.List.of(dish), new Session(app).getRecommendations(order));
        verify(orderController).getRecommendations(order);
    }
}
