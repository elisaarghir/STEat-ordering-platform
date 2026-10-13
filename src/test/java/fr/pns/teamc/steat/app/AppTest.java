package fr.pns.teamc.steat.app;

import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.user.UserProfile;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AppTest {

    @Test
    void testCreateSession() {
        Session session = App.createSession();

        assertNotNull(session);

    }

    // the real App (no mock) wires the recommendation without any exception
    @Test
    void testRecommendationsWithRealApp() {
        Session session = App.createSession();
        UserProfile user = session.register("test", new Location("Nice", "foo", 1));
        Restaurant restaurant = new Restaurant("Test Restaurant", new Location("Nice", "foo", 1));
        Order order = session.order(user, restaurant);

        assertTrue(session.getRecommendations(order).isEmpty());
    }
}
