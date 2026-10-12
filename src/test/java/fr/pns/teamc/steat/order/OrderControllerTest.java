package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.delivery.DeliveryEventListener;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.DeliveryStatus;
import fr.pns.teamc.steat.delivery.DeliveryService;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.order.OrderController.Order;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.payment.ExternalPaymentService;
import fr.pns.teamc.steat.payment.PaymentService;
import fr.pns.teamc.steat.recommendation.RecommendationStrategy;
import fr.pns.teamc.steat.user.UserManager;
import fr.pns.teamc.steat.user.UserProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.time.LocalTime;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderControllerTest {

    private OrderController orderController;
    private Dish margherita;
    private Dish calzone;
    private UserProfile userProfile;

    @BeforeEach
    void setUp() {

        App appSingleton = Mockito.mock(App.class);
        DeliveryService deliveryService = new ExternalDeliveryService();

        Mockito.when(appSingleton.getDeliveryService()).thenReturn(deliveryService);
        Mockito.when(appSingleton.getPaymentService()).thenReturn(new ExternalPaymentService());

        UserManager userManager = new UserManager();
        Mockito.when(appSingleton.getUserManager()).thenReturn(userManager);

        userProfile = userManager.factory().createUser("Thomas", new Location("Nice", "foo", 1));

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

        orderController.processOrder(userProfile, order);
    }

    // US4 – a non-empty order asks the external delivery service exactly once
    @Test
    void testProcessOrderAsksExternalDeliveryService() {
        App app = mock(App.class);
        DeliveryService deliveryService = spy(new ExternalDeliveryService());
        when(app.getDeliveryService()).thenReturn(deliveryService);
        when(app.getPaymentService()).thenReturn(new ExternalPaymentService());

        OrderController controller = new OrderController(app);
        Order order = controller.createOrder();
        order.addDish(margherita, 2);

        controller.processOrder(userProfile, order);

        verify(app).getDeliveryService();
        verify(deliveryService, times(1)).askForDelivery();
    }

    private Random deliveryRandom(double statusDraw) {
        Random random = mock(Random.class);
        when(random.nextInt(anyInt())).thenReturn(0);
        when(random.nextDouble()).thenReturn(statusDraw);
        return random;
    }

    private OrderInfos processOrderWithDelivery(ExternalDeliveryService deliveryService) {
        App app = mock(App.class);
        PaymentService paymentService = mock(PaymentService.class);
        when(paymentService.requestPayment()).thenReturn(true);
        when(app.getDeliveryService()).thenReturn(deliveryService);
        when(app.getPaymentService()).thenReturn(paymentService);

        OrderController controller = new OrderController(app);
        deliveryService.addListener(controller.getOrderSaver());
        Order order = controller.createOrder();
        order.addDish(margherita, 2);

        controller.processOrder(userProfile, order);

        List<OrderInfos> savedOrders = controller.getOrderSaver().getOrders(userProfile).toList();
        assertEquals(1, savedOrders.size());
        return savedOrders.get(0);
    }

    @Test
    void testProcessOrderSuccessfulDeliveryUpdatesSavedOrder() {
        OrderInfos saved = processOrderWithDelivery(new ExternalDeliveryService(deliveryRandom(0.5)));

        assertEquals(DeliveryStatus.SUCCESS, saved.deliveryStatus());
    }

    @Test
    void testProcessOrderFailedDeliveryUpdatesSavedOrder() {
        OrderInfos saved = processOrderWithDelivery(new ExternalDeliveryService(deliveryRandom(0.1)));

        assertEquals(DeliveryStatus.FAILED, saved.deliveryStatus());
    }

    @Test
    void testProcessOrderNotifiesDeliveryListeners() {
        ExternalDeliveryService deliveryService = new ExternalDeliveryService(deliveryRandom(0.5));
        DeliveryEventListener listener = mock(DeliveryEventListener.class);
        deliveryService.addListener(listener);

        processOrderWithDelivery(deliveryService);

        verify(listener, times(2)).onDeliveryUpdate(any());
        verify(listener, never()).onDeliveryFailure(any());
    }

    @Test
    void testRefusedPaymentDoesNotStartDelivery() {
        App app = mock(App.class);
        DeliveryService deliveryService = spy(new ExternalDeliveryService());
        PaymentService paymentService = mock(PaymentService.class);
        when(app.getDeliveryService()).thenReturn(deliveryService);
        when(app.getPaymentService()).thenReturn(paymentService);
        when(paymentService.requestPayment()).thenReturn(false);

        OrderController controller = new OrderController(app);
        Order order = controller.createOrder();
        order.addDish(margherita, 2);

        controller.processOrder(userProfile, order);

        verify(deliveryService, never()).completeDelivery(any());
        assertEquals(0, controller.getOrderSaver().getOrders(userProfile).count());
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
        Order order = controller.createOrder();
        order.addDish(calzone, 1);

        controller.processOrder(userProfile, order);

        verify(random).nextInt(4);
        verify(random).nextInt(3);
        verify(deliveryService).askForDelivery();
        DeliveryInfos infos = deliveryService.askForDelivery();
        assertEquals(LocalTime.of(12, 30), infos.time());
        assertEquals(new Location("Biot", "Route des Colles", 930), infos.location());
    }

    // US4 – an empty order is not sent to the external delivery service
    @Test
    void testProcessEmptyOrderDoesNotAskForDelivery() {
        App app = mock(App.class);
        DeliveryService deliveryService = spy(new ExternalDeliveryService());
        when(app.getDeliveryService()).thenReturn(deliveryService);

        OrderController controller = new OrderController(app);
        Order order = controller.createOrder();

        controller.processOrder(userProfile, order);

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
        Order order = controller.createOrder();
        order.addDish(margherita, 2);
        order.addDish(calzone, 1);

        controller.processOrder(userProfile, order);

        assertEquals(List.of(new OrderItem(margherita, 2), new OrderItem(calzone, 1)), order.getOrderItems());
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
        Order order = controller.createOrder();
        order.addDish(margherita, 2);

        controller.processOrder(userProfile, order);

        verify(paymentService, times(1)).requestPayment();
    }

    //P1 - an empty order does not request payment
    @Test
    void testProcessEmptyOrderDoesNotRequestPayment() {
        App app = mock(App.class);
        PaymentService paymentService = mock(PaymentService.class);
        when(app.getPaymentService()).thenReturn(paymentService);

        OrderController controller = new OrderController(app);
        Order order = controller.createOrder();

        controller.processOrder(userProfile, order);

        verify(app, never()).getPaymentService();
        verifyNoInteractions(paymentService);
    }

    // an empty order gets no recommendation and the strategy is not even asked
    @Test
    void testGetRecommendationsEmptyOrder() {
        App app = mock(App.class);
        RecommendationStrategy strategy = mock(RecommendationStrategy.class);
        when(app.getRecommendationStrategy()).thenReturn(strategy);
        OrderController controller = new OrderController(app);

        assertTrue(controller.getRecommendations(controller.createOrder()).isEmpty());
        verifyNoInteractions(strategy);
    }

    // a non-empty order is delegated to the RecommendationStrategy
    @Test
    void testGetRecommendationsDelegatesToStrategy() {
        App app = mock(App.class);
        RecommendationStrategy strategy = mock(RecommendationStrategy.class);
        when(app.getRecommendationStrategy()).thenReturn(strategy);
        OrderController controller = new OrderController(app);
        Order order = controller.createOrder();
        order.addDish(margherita, 1);
        when(strategy.suggest(order)).thenReturn(List.of(calzone));

        assertEquals(List.of(calzone), controller.getRecommendations(order));
        verify(strategy).suggest(order);
    }
}