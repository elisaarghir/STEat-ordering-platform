package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.catalog.RestaurantType;
import fr.pns.teamc.steat.order.OrderController.Order;
import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OrderControllerTest {

    private OrderController orderController;
    private Dish margherita;
    private Dish calzone;
    private Restaurant pizzeria;

    @BeforeEach
    void setUp() {
        orderController = new OrderController();
        margherita = new Dish("Margherita", 12, "Tomato, mozzarella, basil");
        calzone = new Dish("Calzone", 14, "Folded pizza with ham and cheese");
        pizzeria = new Restaurant("Les choix d'Anna", RestaurantType.RESTAURANT, new Location("Nice","Boulevard Carnot",23));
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
        order.addDish(margherita, 2,pizzeria);

        List<OrderItem> items = order.getOrderItems();
        assertEquals(1, items.size());

        OrderItem item = items.getFirst();
        assertEquals(margherita, item.getDish());
        assertEquals(2, item.getAmount());
    }

    // add multiple dishes to an order
    @Test
    void testAddMultipleDishesToOrder() {
        Order order = orderController.createOrder();
        order.addDish(margherita, 2,pizzeria);
        order.addDish(calzone, 1,pizzeria);

        List<OrderItem> items = order.getOrderItems();
        assertEquals(2, items.size());

        assertEquals(margherita, items.get(0).getDish());
        assertEquals(2, items.get(0).getAmount());
        assertEquals(calzone, items.get(1).getDish());
        assertEquals(1, items.get(1).getAmount());
    }

    // adding dishes to one order does not affect other orders
    @Test
    void testOrdersAreIndependent() {
        Order order1 = orderController.createOrder();
        Order order2 = orderController.createOrder();

        order1.addDish(margherita, 3,pizzeria);

        List<OrderItem> items1 = order1.getOrderItems();
        List<OrderItem> items2 = order2.getOrderItems();

        assertEquals(1, items1.size());
        assertEquals(0, items2.size());
    }

    // OrderItem correctly stores dish and amount
    @Test
    void testOrderItemRecord() {
        OrderItem item = new OrderItem(margherita, 3,pizzeria);

        assertEquals(margherita, item.getDish());
        assertEquals(3, item.getAmount());
    }

    // OrderItem equality
    @Test
    void testOrderItemEqualsAndHashCode() {
        OrderItem item1 = new OrderItem(margherita, 2,pizzeria);
        OrderItem item2 = new OrderItem(margherita, 2,pizzeria);
        OrderItem item3 = new OrderItem(calzone, 2,pizzeria);

        assertNotEquals(item1, item2);
        assertNotEquals(item1, item3);
    }

    // OrderItem stores the associated restaurant
    @Test
    void testOrderItemStoresRestaurant() {
        OrderItem item = new OrderItem(margherita, 2, pizzeria);

        assertEquals(pizzeria, item.getRestaurant());
    }

    // R6 – OrderItem computes total price without discount
    @Test
    void testOrderItemTotalPriceWithoutDiscount() {
        // margherita cost is 12, amount is 2, discount is 0% -> 12 * 2 * (100 - 0) / 100 = 24
        OrderItem item = new OrderItem(margherita, 2, pizzeria);

        assertEquals(24, item.getTotalPrice());
    }

    // R6 – OrderItem computes total price with discount
    @Test
    void testOrderItemTotalPriceWithDiscount() {
        pizzeria.addDiscount(25);
        // margherita cost is 12, amount is 2, discount is 25% -> 12 * 2 * (100 - 25) / 100 = 18
        OrderItem item = new OrderItem(margherita, 2, pizzeria);

        assertEquals(18, item.getTotalPrice());
    }

    // R6 – OrderItem computes total price with 100% discount
    @Test
    void testOrderItemTotalPriceWithFullDiscount() {
        pizzeria.addDiscount(100);
        OrderItem item = new OrderItem(margherita, 2, pizzeria);

        assertEquals(0, item.getTotalPrice());
    }

    // R6 – adding dish with discount to order computes correct total price
    @Test
    void testAddDishToOrderWithDiscount() {
        pizzeria.addDiscount(50);
        Order order = orderController.createOrder();
        order.addDish(margherita, 1, pizzeria);

        List<OrderItem> items = order.getOrderItems();
        assertEquals(1, items.size());
        assertEquals(6, items.getFirst().getTotalPrice());
    }
}
