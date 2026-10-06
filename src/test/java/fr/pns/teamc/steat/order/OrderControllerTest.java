package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.delivery.DeliveryService;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.order.OrderController.Order;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OrderControllerTest {

    private OrderController orderController;
    private Dish margherita;
    private Dish calzone;

    @BeforeEach
    void setUp() {

        App appSingleton = Mockito.mock(App.class);
        DeliveryService deliveryService = new ExternalDeliveryService();

        Mockito.when(appSingleton.getDeliveryService()).thenReturn(deliveryService);

        orderController = new OrderController(appSingleton);
        margherita = new Dish("Margherita", 12, "Tomato, mozzarella, basil");
        calzone = new Dish("Calzone", 14, "Folded pizza with ham and cheese");
    }

    // OrderController can be instantiated
    @Test
    void testOrderControllerInstantiation() {
        assertNotNull(orderController);
    }

    // createOrder returns a non-null Order instance
    @Test
    void testCreateOrderNotNull() {
        Order order = orderController.createOrder();
        assertNotNull(order);
    }

    // each call to createOrder creates a distinct Order instance
    @Test
    void testCreateOrderReturnsNewInstanceEachTime() {
        Order order1 = orderController.createOrder();
        Order order2 = orderController.createOrder();

        assertNotNull(order1);
        assertNotNull(order2);
        assertNotSame(order1, order2);
    }

    // Order contains an items list initialized to empty
    @Test
    void testOrderInitiallyHasEmptyItems() {
        Order order = orderController.createOrder();
        List<OrderItem> items = order.getOrderItems();

        assertNotNull(items);
        assertTrue(items.isEmpty());
    }

    // add a dish to an order adds an OrderItem with dish and amount
    @Test
    void testAddDishToOrder() {
        Order order = orderController.createOrder();
        order.addDish(margherita, 2);

        List<OrderItem> items = order.getOrderItems();
        assertEquals(1, items.size());

        OrderItem item = items.getFirst();
        assertEquals(margherita, item.dish());
        assertEquals(2, item.amount());
    }

    // add multiple dishes to an order
    @Test
    void testAddMultipleDishesToOrder() {
        Order order = orderController.createOrder();
        order.addDish(margherita, 2);
        order.addDish(calzone, 1);

        List<OrderItem> items = order.getOrderItems();
        assertEquals(2, items.size());

        assertEquals(margherita, items.get(0).dish());
        assertEquals(2, items.get(0).amount());
        assertEquals(calzone, items.get(1).dish());
        assertEquals(1, items.get(1).amount());
    }

    // adding dishes to one order does not affect other orders
    @Test
    void testOrdersAreIndependent() {
        Order order1 = orderController.createOrder();
        Order order2 = orderController.createOrder();

        order1.addDish(margherita, 3);

        List<OrderItem> items1 = order1.getOrderItems();
        List<OrderItem> items2 = order2.getOrderItems();

        assertEquals(1, items1.size());
        assertEquals(0, items2.size());
    }

    // OrderItem correctly stores dish and amount
    @Test
    void testOrderItemRecord() {
        OrderItem item = new OrderItem(margherita, 3);

        assertEquals(margherita, item.dish());
        assertEquals(3, item.amount());
    }

    // OrderItem equality
    @Test
    void testOrderItemEqualsAndHashCode() {
        OrderItem item1 = new OrderItem(margherita, 2);
        OrderItem item2 = new OrderItem(margherita, 2);
        OrderItem item3 = new OrderItem(calzone, 2);

        assertEquals(item1, item2);
        assertNotEquals(item1, item3);
    }

    @Test
    void testOrderCompletion(){

        Order order = orderController.createOrder();

        order.addDish(margherita, 100);
        order.addDish(calzone, 500);
        assertEquals(2, order.getOrderItems().size());

        orderController.processOrder(order);
    }
}