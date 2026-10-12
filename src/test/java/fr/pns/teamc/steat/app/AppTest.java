package fr.pns.teamc.steat.app;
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
        fr.pns.teamc.steat.order.OrderController.Order order = session.order();

        assertTrue(session.getRecommendations(order).isEmpty());

        session.getCatalog().findFirst().ifPresent(restaurant ->
                restaurant.getDishes().findFirst().ifPresent(d -> order.addDish(d, 1)));
        assertDoesNotThrow(() -> assertTrue(session.getRecommendations(order).size() <= 2));
    }
}