package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.capacityPolicy.CapacityPolicy;
import fr.pns.teamc.steat.capacityPolicy.FixedSlotCapacityPolicy;
import fr.pns.teamc.steat.capacityPolicy.OpeningHours;
import fr.pns.teamc.steat.capacityPolicy.TimeSlot;
import fr.pns.teamc.steat.capacityPolicy.WorkloadCapacityPolicy;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.catalog.RestaurantType;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.DeliveryService;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.payment.ExternalPaymentService;
import fr.pns.teamc.steat.payment.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderControllerTest {

    private OrderController orderController;
    private Restaurant restaurant;
    private Dish margherita;
    private Dish calzone;

    @BeforeEach
    void setUp() {

        App appSingleton = Mockito.mock(App.class);
        DeliveryService deliveryService = new ExternalDeliveryService();
        restaurant = mock(Restaurant.class);

        Mockito.when(appSingleton.getDeliveryService()).thenReturn(deliveryService);
        Mockito.when(appSingleton.getPaymentService()).thenReturn(new ExternalPaymentService());
        when(restaurant.getPreparationTime(any(Order.class), any(LocalDateTime.class))).thenAnswer(invocation -> invocation.<LocalDateTime>getArgument(1).plusMinutes(30));
        when(restaurant.reservePreparation(any(Order.class), any(LocalDateTime.class))).thenAnswer(invocation -> invocation.<LocalDateTime>getArgument(1).plusMinutes(30));

        orderController = new OrderController(appSingleton);
        margherita = new Dish("Margherita", 12, "Tomato, mozzarella, basil", 10);
        calzone = new Dish("Calzone", 14, "Folded pizza with ham and cheese", 10);
    }

    // OrderController can be instantiated
    @Test
    void testOrderControllerInstantiation() {
        assertNotNull(orderController);
    }

    // createOrder returns a non-null Order instance
    @Test
    void testCreateOrderNotNull() {
        Order order = orderController.createOrder(restaurant);
        assertNotNull(order);
        assertSame(restaurant, order.getRestaurant());
    }

    @Test
    void testCreateOrderRejectsNullRestaurant() {
        assertThrows(IllegalArgumentException.class, () -> orderController.createOrder(null));
    }

    // each call to createOrder creates a distinct Order instance
    @Test
    void testCreateOrderReturnsNewInstanceEachTime() {
        Order order1 = orderController.createOrder(restaurant);
        Order order2 = orderController.createOrder(restaurant);

        assertNotNull(order1);
        assertNotNull(order2);
        assertNotSame(order1, order2);
    }

    // Order contains an items list initialized to empty
    @Test
    void testOrderInitiallyHasEmptyItems() {
        Order order = orderController.createOrder(restaurant);
        List<OrderItem> items = order.getOrderItems();

        assertNotNull(items);
        assertTrue(items.isEmpty());
    }

    // add a dish to an order adds an OrderItem with dish and amount
    @Test
    void testAddDishToOrder() {
        Order order = orderController.createOrder(restaurant);
        order.addDish(margherita, 2);

        List<OrderItem> items = order.getOrderItems();
        assertEquals(1, items.size());

        OrderItem item = items.getFirst();
        assertSame(order, item.order());
        assertEquals(margherita, item.dish());
        assertEquals(2, item.amount());
    }

    // add multiple dishes to an order
    @Test
    void testAddMultipleDishesToOrder() {
        Order order = orderController.createOrder(restaurant);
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
        Order order1 = orderController.createOrder(restaurant);
        Order order2 = orderController.createOrder(restaurant);

        order1.addDish(margherita, 3);

        List<OrderItem> items1 = order1.getOrderItems();
        List<OrderItem> items2 = order2.getOrderItems();

        assertEquals(1, items1.size());
        assertEquals(0, items2.size());
    }

    // OrderItem correctly stores dish and amount
    @Test
    void testOrderItemRecord() {
        Order order = orderController.createOrder(restaurant);
        OrderItem item = new OrderItem(order, margherita, 3);

        assertSame(order, item.order());
        assertEquals(margherita, item.dish());
        assertEquals(3, item.amount());
    }

    // OrderItem equality
    @Test
    void testOrderItemEqualsAndHashCode() {
        Order order = orderController.createOrder(restaurant);
        OrderItem item1 = new OrderItem(order, margherita, 2);
        OrderItem item2 = new OrderItem(order, margherita, 2);
        OrderItem item3 = new OrderItem(order, calzone, 2);

        assertEquals(item1, item2);
        assertNotEquals(item1, item3);
    }

    @Test
    void testOrderCompletion(){

        Order order = orderController.createOrder(restaurant);

        order.addDish(margherita, 100);
        order.addDish(calzone, 500);
        assertEquals(2, order.getOrderItems().size());

        orderController.processOrder(order);
    }

    // US4 – a non-empty order asks the external delivery service exactly once
    @Test
    void testProcessOrderAsksExternalDeliveryService() {
        App app = mock(App.class);
        DeliveryService deliveryService = spy(new ExternalDeliveryService());
        when(app.getDeliveryService()).thenReturn(deliveryService);
        when(app.getPaymentService()).thenReturn(new ExternalPaymentService());

        OrderController controller = new OrderController(app);
        Order order = controller.createOrder(restaurant);
        order.addDish(margherita, 2);

        controller.processOrder(order);

        verify(app).getDeliveryService();
        verify(deliveryService, times(1)).askForDelivery();
    }

    // US4 – the external delivery service picks the time slot and the location with its Random
    @Test
    void testProcessOrderUsesRandomTimeSlotAndLocation() {
        Random random = mock(Random.class);
        when(random.nextInt(4)).thenReturn(1);
        when(random.nextInt(3)).thenReturn(0);

        App app = mock(App.class);
        DeliveryService deliveryService = spy(new ExternalDeliveryService(random));
        when(app.getDeliveryService()).thenReturn(deliveryService);
        when(app.getPaymentService()).thenReturn(new ExternalPaymentService());

        OrderController controller = new OrderController(app);
        Order order = controller.createOrder(restaurant);
        order.addDish(calzone, 1);

        controller.processOrder(order);

        verify(random).nextInt(4);
        verify(random).nextInt(3);
        verify(deliveryService).askForDelivery();
        assertEquals(new DeliveryInfos(LocalTime.of(12, 30), new Location("Biot", "Route des Colles", 930)), deliveryService.askForDelivery());
    }

    // US4 – an empty order is not sent to the external delivery service
    @Test
    void testProcessEmptyOrderDoesNotAskForDelivery() {
        App app = mock(App.class);
        DeliveryService deliveryService = spy(new ExternalDeliveryService());
        when(app.getDeliveryService()).thenReturn(deliveryService);

        OrderController controller = new OrderController(app);
        Order order = controller.createOrder(restaurant);

        controller.processOrder(order);

        verify(app, never()).getDeliveryService();
        verifyNoInteractions(deliveryService);
    }

    // US4 – processing an order does not change its items
    @Test
    void testProcessOrderKeepsOrderItems() {
        App app = mock(App.class);
        DeliveryService deliveryService = spy(new ExternalDeliveryService());
        when(app.getDeliveryService()).thenReturn(deliveryService);
        when(app.getPaymentService()).thenReturn(new ExternalPaymentService());

        OrderController controller = new OrderController(app);
        Order order = controller.createOrder(restaurant);
        order.addDish(margherita, 2);
        order.addDish(calzone, 1);
        List<OrderItem> itemsBeforeProcessing = order.getOrderItems();

        controller.processOrder(order);

        assertEquals(itemsBeforeProcessing, order.getOrderItems());
    }

    //P1 - one order can be processed only once
    @Test
    void testProcessOrderRequestsPayment() {
        App app = mock(App.class);
        DeliveryService deliveryService = spy(new ExternalDeliveryService());
        PaymentService paymentService = mock(PaymentService.class);
        when(app.getDeliveryService()).thenReturn(deliveryService);
        when(app.getPaymentService()).thenReturn(paymentService);
        when(paymentService.requestPayment()).thenReturn(true);

        OrderController controller = new OrderController(app);
        Order order = controller.createOrder(restaurant);
        order.addDish(margherita, 2);

        controller.processOrder(order);

        verify(paymentService, times(1)).requestPayment();
    }

    //P1 - an empty order does not request payment
    @Test
    void testProcessEmptyOrderDoesNotRequestPayment() {
        App app = mock(App.class);
        PaymentService paymentService = mock(PaymentService.class);
        when(app.getPaymentService()).thenReturn(paymentService);

        OrderController controller = new OrderController(app);
        Order order = controller.createOrder(restaurant);

        controller.processOrder(order);

        verify(app, never()).getPaymentService();
        verifyNoInteractions(paymentService);
    }

    @Test
    void testSuccessfulOrderReservesFixedSlotCapacity() {
        LocalDateTime evaluationTime = LocalDate.of(2026, 10, 12).atTime(12, 0);
        TimeSlot timeSlot = new TimeSlot(evaluationTime, evaluationTime.plusMinutes(30));
        Restaurant fixedSlotRestaurant = restaurantWithPolicy(new FixedSlotCapacityPolicy(Map.of(timeSlot, 3)));
        App app = appWithPaymentResult(true);
        OrderController controller = new OrderController(app);
        Order order = controller.createOrder(fixedSlotRestaurant);
        order.addDish(margherita, 2);

        controller.processOrder(order, evaluationTime);

        assertEquals(timeSlot.endTime(), order.getPreparationTime());
        assertEquals(2, fixedSlotRestaurant.getPreparationSchedule().countDishesInFixedSlot(timeSlot));
    }

    @Test
    void testSuccessfulOrderReservesWorkloadCapacity() {
        LocalDateTime evaluationTime = LocalDate.of(2026, 10, 12).atTime(12, 0);
        Restaurant workloadRestaurant = restaurantWithPolicy(new WorkloadCapacityPolicy());
        App app = appWithPaymentResult(true);
        OrderController controller = new OrderController(app);
        Order order = controller.createOrder(workloadRestaurant);
        order.addDish(margherita, 2);

        controller.processOrder(order, evaluationTime);

        assertEquals(evaluationTime.plusMinutes(10), order.getPreparationTime());
        assertEquals(2, workloadRestaurant.getPreparationSchedule().getScheduledUnitCount(order.getOrderItems().getFirst()));
        assertEquals(1, workloadRestaurant.getPreparationSchedule().getCookSchedule(1).size());
    }

    @Test
    void testFailedPaymentDoesNotReserveCapacity() {
        LocalDateTime evaluationTime = LocalDate.of(2026, 10, 12).atTime(12, 0);
        TimeSlot timeSlot = new TimeSlot(evaluationTime, evaluationTime.plusMinutes(30));
        Restaurant fixedSlotRestaurant = restaurantWithPolicy(new FixedSlotCapacityPolicy(Map.of(timeSlot, 3)));
        App app = appWithPaymentResult(false);
        OrderController controller = new OrderController(app);
        Order order = controller.createOrder(fixedSlotRestaurant);
        order.addDish(margherita, 2);

        controller.processOrder(order, evaluationTime);

        assertNull(order.getPreparationTime());
        assertTrue(fixedSlotRestaurant.getPreparationSchedule().isEmpty());
    }

    @Test
    void testFailedPaymentCalculatesCapacityWithoutReservingIt() {
        App app = appWithPaymentResult(false);
        OrderController controller = new OrderController(app);
        Order order = controller.createOrder(restaurant);
        LocalDateTime evaluationTime = LocalDate.of(2026, 10, 12).atTime(12, 0);
        order.addDish(margherita, 1);

        controller.processOrder(order, evaluationTime);

        verify(restaurant).getPreparationTime(order, evaluationTime);
        verify(restaurant, never()).reservePreparation(any(Order.class), any(LocalDateTime.class));
        assertNull(order.getPreparationTime());
    }

    private Restaurant restaurantWithPolicy(CapacityPolicy capacityPolicy) {
        Restaurant configuredRestaurant = new Restaurant("PolyPizza", RestaurantType.RESTAURANT, new Location("Biot", "Route des Colles", 930));
        configuredRestaurant.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2)));
        configuredRestaurant.setCapacityPolicy(capacityPolicy);
        return configuredRestaurant;
    }

    private App appWithPaymentResult(boolean paymentResult) {
        App app = mock(App.class);
        DeliveryService deliveryService = mock(DeliveryService.class);
        PaymentService paymentService = mock(PaymentService.class);
        when(app.getDeliveryService()).thenReturn(deliveryService);
        when(app.getPaymentService()).thenReturn(paymentService);
        when(paymentService.requestPayment()).thenReturn(paymentResult);
        return app;
    }
}
