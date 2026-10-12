package fr.pns.teamc.steat.app;

import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.order.OrderController;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SessionTest {

    @Test
    void testOrder() {
        Session session = App.createSession();

        assertNotNull(session);
        assertInstanceOf(Order.class, session.order());
    }

    // US4 – completeOrder sends the same order to the OrderController
    @Test
    void testCompleteOrderCallsProcessOrder() {
        App app = mock(App.class);
        OrderController orderController = mock(OrderController.class);
        when(app.getOrderController()).thenReturn(orderController);

        Order order = new OrderController(app).createOrder();
        Session session = new Session(app);

        session.completeOrder(order);

        verify(orderController, times(1)).processOrder(order);
    }
}
