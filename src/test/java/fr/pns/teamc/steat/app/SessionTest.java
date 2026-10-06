package fr.pns.teamc.steat.app;

import fr.pns.teamc.steat.order.OrderController;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SessionTest {

    @Test
    void testOrder() {
        Session session = App.createSession();

        assertNotNull(session);
        assertInstanceOf(OrderController.Order.class, session.order());
    }
}
