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
import fr.pns.teamc.steat.delivery.DeliveryEventListener;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.DeliveryRequest;
import fr.pns.teamc.steat.delivery.DeliveryStatus;
import fr.pns.teamc.steat.delivery.DeliveryService;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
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
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderControllerTest {

    private OrderController orderController;
    private Dish margherita;
    private Dish calzone;
    private Restaurant pizzeria;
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
        Order order = orderController.createOrder(userProfile,pizzeria);
        assertNotNull(order);
    }

    // each call to createOrder creates a distinct Order instance
    @Test
    void testCreateOrderReturnsNewInstanceEachTime() {
        Order order1 = orderController.createOrder(userProfile,pizzeria);
        Order order2 = orderController.createOrder(userProfile,pizzeria);

        assertNotNull(order1);
        assertNotNull(order2);
        assertNotSame(order1, order2);
    }

    // Order contains an items list initialized to empty
    @Test
    void testOrderInitiallyHasEmptyItems() {
        Order order = orderController.createOrder(userProfile,pizzeria);
        List<OrderItem> items = order.getOrderItems();

        assertNotNull(items);
        assertTrue(items.isEmpty());
    }

    // add a dish to an order adds an OrderItem with dish and amount
    @Test
    void testAddDishToOrder() {
        Order order = orderController.createOrder(userProfile,pizzeria);
        order.addDish(margherita, 2);

        List<OrderItem> items = order.getOrderItems();
        assertEquals(1, items.size());

        OrderItem item = items.getFirst();
        assertEquals(margherita, item.dish());
        assertEquals(2, item.getAmount());
    }

    // add multiple dishes to an order
    @Test
    void testAddMultipleDishesToOrder() {
        Order order = orderController.createOrder(userProfile,pizzeria);
        order.addDish(margherita, 2);
        order.addDish(calzone, 1);

        List<OrderItem> items = order.getOrderItems();
        assertEquals(2, items.size());

        assertEquals(margherita, items.get(0).dish());
        assertEquals(2, items.get(0).getAmount());
        assertEquals(calzone, items.get(1).dish());
        assertEquals(1, items.get(1).getAmount());
    }

    // adding dishes to one order does not affect other orders
    @Test
    void testOrdersAreIndependent() {
        Order order1 = orderController.createOrder(userProfile,pizzeria);
        Order order2 = orderController.createOrder(userProfile,pizzeria);

        order1.addDish(margherita, 3);

        List<OrderItem> items1 = order1.getOrderItems();
        List<OrderItem> items2 = order2.getOrderItems();

        assertEquals(1, items1.size());
        assertEquals(0, items2.size());
    }

    // OrderItem correctly stores dish and amount
    @Test
    void testOrderItemRecord() {
        OrderItem item = new OrderItem(margherita, 3, pizzeria, 2);

        assertEquals(margherita, item.dish());
        assertEquals(3, item.getAmount());
    }

    // OrderItem equality
    @Test
    void testOrderItemEqualsAndHashCode() {
        OrderItem item1 = new OrderItem(margherita, 2,pizzeria,2);
        OrderItem item2 = new OrderItem(margherita, 2,pizzeria,2);
        OrderItem item3 = new OrderItem(calzone, 2,pizzeria,2);

        assertNotEquals(item1, item2);
        assertNotEquals(item1, item3);
    }

    // OrderItem stores the associated restaurant
    @Test
    void testOrderItemStoresRestaurant() {
        OrderItem item = new OrderItem(margherita, 2, pizzeria,2);

        assertEquals(pizzeria, item.getRestaurant());
    }

    // R6 – OrderItem computes total price without discount
    @Test
    void testOrderItemTotalPriceWithoutDiscount() {
        // margherita cost is 12, amount is 2, discount is 0% -> 12 * 2 * (100 - 0) / 100 = 24
        OrderItem item = new OrderItem(margherita, 2, pizzeria,0);

        assertEquals(24, item.getTotalPrice());
    }

    // R6 – OrderItem computes total price with discount
    @Test
    void testOrderItemTotalPriceWithDiscount() {
        pizzeria.addDiscount(25);
        // margherita cost is 12, amount is 2, discount is 25% -> 12 * 2 * (100 - 25) / 100 = 18
        OrderItem item = new OrderItem(margherita, 2, pizzeria,0);

        assertEquals(18, item.getTotalPrice());
    }

    // R6 – OrderItem computes total price with 100% discount
    @Test
    void testOrderItemTotalPriceWithFullDiscount() {
        pizzeria.addDiscount(100);
        OrderItem item = new OrderItem(margherita, 2, pizzeria,0);

        assertEquals(0, item.getTotalPrice());
    }

    // R6 – adding dish with discount to order computes correct total price
    @Test
    void testAddDishToOrderWithDiscount() {
        pizzeria.addDiscount(50);
        Order order = orderController.createOrder(userProfile,pizzeria);
        order.addDish(margherita, 1);

        List<OrderItem> items = order.getOrderItems();
        assertEquals(1, items.size());
        assertEquals(6, items.getFirst().getTotalPrice());
    }

    @Test
    void testOrderCompletion(){

        Order order = orderController.createOrder(userProfile,pizzeria);

        order.addDish(margherita, 100);
        order.addDish(calzone, 500);
        assertEquals(2, order.getOrderItems().size());

        validate(order);
        orderController.processOrder(userProfile, order);
    }

    // US4 – a non-empty order asks the external delivery service exactly once
    @Test
    void testProcessOrderAsksExternalDeliveryService() {
        App app = mock(App.class);
        DeliveryService deliveryService = spy(new ExternalDeliveryService());
        PaymentService paymentService = mock(PaymentService.class);
        when(paymentService.requestPayment()).thenReturn(true);
        when(app.getDeliveryService()).thenReturn(deliveryService);
        when(app.getPaymentService()).thenReturn(paymentService);

        OrderController controller = new OrderController(app);
        Order order = controller.createOrder(userProfile,pizzeria);
        order.addDish(margherita, 2);

        validate(order);
        controller.processOrder(userProfile, order);

        verify(app).getDeliveryService();
        verify(deliveryService, times(1)).askForDelivery(any(DeliveryRequest.class));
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
        deliveryService.addDeliveryListener(controller.getOrderSaver());
        Order order = controller.createOrder(userProfile, pizzeria);
        order.addDish(margherita, 2);

        validate(order);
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
        deliveryService.addDeliveryListener(listener);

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
        Order order = controller.createOrder(userProfile, pizzeria);
        order.addDish(margherita, 2);

        validate(order);
        controller.processOrder(userProfile, order);

        verify(deliveryService, never()).completeDelivery(any());
        assertEquals(0, controller.getOrderSaver().getOrders(userProfile).count());
    }

    @Test
    void testProcessOrderSendsTheOrderDataToTheDeliveryService() {
        App app = mock(App.class);
        DeliveryService deliveryService = spy(new ExternalDeliveryService());
        PaymentService paymentService = mock(PaymentService.class);
        when(paymentService.requestPayment()).thenReturn(true);
        when(app.getDeliveryService()).thenReturn(deliveryService);
        when(app.getPaymentService()).thenReturn(paymentService);

        OrderController controller = new OrderController(app);
        Order order = controller.createOrder(userProfile,pizzeria);
        order.addDish(calzone, 1);

        validate(order);
        controller.processOrder(userProfile, order);

        verify(deliveryService).askForDelivery(new DeliveryRequest(pizzeria.getLocation(), CAMPUS, LocalTime.of(12, 30), "Thomas"));
        DeliveryInfos infos = controller.getOrderSaver().getOrders(userProfile).findFirst().orElseThrow().deliveryInfos();
        assertEquals(LocalTime.of(12, 30), infos.time());
        assertEquals(CAMPUS, infos.location());
    }

    // US4 – an empty order is not sent to the external delivery service
    @Test
    void testProcessEmptyOrderDoesNotAskForDelivery() {
        App app = mock(App.class);
        DeliveryService deliveryService = spy(new ExternalDeliveryService());
        when(app.getDeliveryService()).thenReturn(deliveryService);

        OrderController controller = new OrderController(app);
        Order order = controller.createOrder(userProfile,pizzeria);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> controller.processOrder(userProfile, order));

        assertEquals("The order must be validated before payment", exception.getMessage());
        verify(app, never()).getDeliveryService();
        verifyNoInteractions(deliveryService);
    }

    // US4 – processing an order does not change its items
    @Disabled //Two OrderItems with identical properties can represent separate orders (distinct objects)
    @Test
    void testProcessOrderKeepsOrderItems() {
        App app = mock(App.class);
        DeliveryService deliveryService = spy(new ExternalDeliveryService());
        when(app.getDeliveryService()).thenReturn(deliveryService);
        when(app.getPaymentService()).thenReturn(new ExternalPaymentService());

        OrderController controller = new OrderController(app);
        Order order = controller.createOrder(userProfile,pizzeria);
        order.addDish(margherita, 2);
        order.addDish(calzone, 1);

        validate(order);
        controller.processOrder(userProfile, order);

        assertEquals(List.of(new OrderItem(margherita, 2,pizzeria,0), new OrderItem(calzone, 1,pizzeria,0)), order.getOrderItems());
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
        Order order = controller.createOrder(userProfile,pizzeria);
        order.addDish(margherita, 2);

        validate(order);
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
        Order order = controller.createOrder(userProfile,pizzeria);

        assertThrows(IllegalStateException.class, () -> controller.processOrder(userProfile, order));

        verify(app, never()).getPaymentService();
        verifyNoInteractions(paymentService);
    }

    // R6 – createOrder counts previous orders from same restaurant
    @Test
    void testCreateOrderCountsPreviousOrders() {
        App app = mock(App.class);
        DeliveryService deliveryService = new ExternalDeliveryService();
        when(app.getDeliveryService()).thenReturn(deliveryService);
        PaymentService paymentService = mock(PaymentService.class);
        when(paymentService.requestPayment()).thenReturn(true);
        when(app.getPaymentService()).thenReturn(paymentService);
        UserManager userManager = new UserManager();
        when(app.getUserManager()).thenReturn(userManager);
        UserProfile user = userManager.factory().createUser("Thomas", new Location("Nice", "foo", 1));

        OrderController controller = new OrderController(app);

        // First order - no previous orders
        Order order1 = controller.createOrder(user, pizzeria);
        order1.addDish(margherita, 1);
        validate(order1);
        controller.processOrder(user, order1);

        // Second order - should have 1 previous order
        Order order2 = controller.createOrder(user, pizzeria);
        order2.addDish(margherita, 1);
        List<OrderItem> items = order2.getOrderItems();
        assertEquals(1, items.size());
        assertEquals(12, items.getFirst().getTotalPrice());
        validate(order2);
        controller.processOrder(user, order2);

        // Third order - should have 2 previous orders
        Order order3 = controller.createOrder(user, pizzeria);
        order3.addDish(margherita, 1);
        validate(order3);
        controller.processOrder(user, order3);
    }

    // R6 – loyalty discount is applied when order count triggers it
    @Test
    void testLoyaltyDiscountAppliedOnQualifyingOrder() {
        pizzeria.addDiscount(0);
        pizzeria.addLoyaltyDiscount(50, 2); // 50% loyalty every 2 orders

        App app = mock(App.class);
        DeliveryService deliveryService = new ExternalDeliveryService();
        when(app.getDeliveryService()).thenReturn(deliveryService);
        PaymentService paymentService = mock(PaymentService.class);
        when(paymentService.requestPayment()).thenReturn(true);
        when(app.getPaymentService()).thenReturn(paymentService);
        UserManager userManager = new UserManager();
        when(app.getUserManager()).thenReturn(userManager);
        UserProfile user = userManager.factory().createUser("Thomas", new Location("Nice", "foo", 1));
        OrderController controller = new OrderController(app);

        // Order 1 (0 previous): nbPreviousOrder == 0, so no loyalty
        Order order1 = controller.createOrder(user, pizzeria);
        order1.addDish(margherita, 1); // 12 * (100-50)/100 = 6
        assertEquals(12, order1.getOrderItems().getFirst().getTotalPrice());
        validate(order1);
        controller.processOrder(user, order1);

        // Order 2 (1 previous): 1 % 2 != 0, no loyalty
        Order order2 = controller.createOrder(user, pizzeria);
        order2.addDish(margherita, 1); // 12 * (100-0)/100 = 12
        assertEquals(12, order2.getOrderItems().getFirst().getTotalPrice());
        validate(order2);
        controller.processOrder(user, order2);

        // Order 3 (2 previous): 2 % 2 == 0, loyalty applies
        Order order3 = controller.createOrder(user, pizzeria);
        order3.addDish(margherita, 1); // 12 * (100-50)/100 = 6
        assertEquals(6, order3.getOrderItems().getFirst().getTotalPrice());
        validate(order3);
        controller.processOrder(user, order3);

        // Order 4 (3 previous): 3 % 2 != 0, no loyalty
        Order order4 = controller.createOrder(user, pizzeria);
        order4.addDish(margherita, 1); // 12 * (100-0)/100 = 12
        assertEquals(12, order4.getOrderItems().getFirst().getTotalPrice());
    }

    // R6 – loyalty discount combines with regular discount
    @Test
    void testLoyaltyDiscountCombinesWithRegularDiscount() {
        pizzeria.addDiscount(20); // 20% regular discount
        pizzeria.addLoyaltyDiscount(30, 3); // 30% loyalty every 3 orders

        App app = mock(App.class);
        DeliveryService deliveryService = new ExternalDeliveryService();
        when(app.getDeliveryService()).thenReturn(deliveryService);
        PaymentService paymentService = mock(PaymentService.class);
        when(paymentService.requestPayment()).thenReturn(true);
        when(app.getPaymentService()).thenReturn(paymentService);
        UserManager userManager = new UserManager();
        when(app.getUserManager()).thenReturn(userManager);
        UserProfile user = userManager.factory().createUser("Thomas", new Location("Nice", "foo", 1));
        OrderController controller = new OrderController(app);

        // Order 1 (0 previous): no previous order, only 20% regular
        Order order1 = controller.createOrder(user, pizzeria);
        order1.addDish(margherita, 2); // 12 * 2 * (100-20)/100 = 19
        assertEquals(19, order1.getOrderItems().getFirst().getTotalPrice());
        validate(order1);
        controller.processOrder(user, order1);

        // Order 2 (1 previous): 1 % 3 != 0, only 20% regular
        Order order2 = controller.createOrder(user, pizzeria);
        order2.addDish(margherita, 2); // 12 * 2 * (100-20)/100 = 19.2 -> 19 (int division)
        assertEquals(19, order2.getOrderItems().getFirst().getTotalPrice());
        validate(order2);
        controller.processOrder(user, order2);

        // Order 3 (2 previous): 2 % 3 != 0, only 20% regular
        Order order3 = controller.createOrder(user, pizzeria);
        order3.addDish(margherita, 2); // 12 * 2 * (100-20)/100 = 19
        assertEquals(19, order3.getOrderItems().getFirst().getTotalPrice());
        validate(order3);
        controller.processOrder(user, order3);

        // Order 4 (3 previous): 3 % 3 == 0, 20% + 30% = 50% total
        Order order4 = controller.createOrder(user, pizzeria);
        order4.addDish(margherita, 2); // 12 * 2 * (100-50)/100 = 12
        assertEquals(12, order4.getOrderItems().getFirst().getTotalPrice());
    }

    // R6 – previous orders from different restaurant don't count
    @Test
    void testPreviousOrdersFromDifferentRestaurantNotCounted() {
        Restaurant otherRestaurant = new Restaurant("Other", RestaurantType.RESTAURANT,
                new Location("Nice", "Other Street", 5));

        pizzeria.addDiscount(0);
        pizzeria.addLoyaltyDiscount(50, 1); // 50% every order
        otherRestaurant.addDiscount(0);
        otherRestaurant.addLoyaltyDiscount(0, 1); // no loyalty

        App app = mock(App.class);
        DeliveryService deliveryService = new ExternalDeliveryService();
        when(app.getDeliveryService()).thenReturn(deliveryService);
        PaymentService paymentService = mock(PaymentService.class);
        when(paymentService.requestPayment()).thenReturn(true);
        when(app.getPaymentService()).thenReturn(paymentService);
        UserManager userManager = new UserManager();
        when(app.getUserManager()).thenReturn(userManager);
        UserProfile user = userManager.factory().createUser("Thomas", new Location("Nice", "foo", 1));
        OrderController controller = new OrderController(app);

        // Place order at other restaurant
        Order otherOrder = controller.createOrder(user, otherRestaurant);
        otherOrder.addDish(calzone, 1);
        validate(otherOrder);
        controller.processOrder(user, otherOrder);

        // First order at pizzeria - no previous order so no loyalty discount
        Order pizzeriaOrder1 = controller.createOrder(user, pizzeria);
        pizzeriaOrder1.addDish(margherita, 1);
        assertEquals(12, pizzeriaOrder1.getOrderItems().getFirst().getTotalPrice());
        validate(pizzeriaOrder1);
        controller.processOrder(user, pizzeriaOrder1);

        // Second order at pizzeria - should get loyalty (1 % 1 == 0)
        Order pizzeriaOrder2 = controller.createOrder(user, pizzeria);
        pizzeriaOrder2.addDish(margherita, 1); // 12 * 50% = 6
        assertEquals(6, pizzeriaOrder2.getOrderItems().getFirst().getTotalPrice());
    }

    // R6 – loyalty discount with high threshold applies on first order (0 % N == 0)
    @Test
    void testHighThresholdLoyaltyDiscountAppliedOnFirstOrder() {
        pizzeria.addDiscount(10); // 10% regular
        pizzeria.addLoyaltyDiscount(20, 10); // 20% loyalty every 10 orders

        App app = mock(App.class);
        DeliveryService deliveryService = new ExternalDeliveryService();
        when(app.getDeliveryService()).thenReturn(deliveryService);
        PaymentService paymentService = mock(PaymentService.class);
        when(paymentService.requestPayment()).thenReturn(true);
        when(app.getPaymentService()).thenReturn(paymentService);
        UserManager userManager = new UserManager();
        when(app.getUserManager()).thenReturn(userManager);
        UserProfile user = userManager.factory().createUser("Thomas", new Location("Nice", "foo", 1));
        OrderController controller = new OrderController(app);

        // Order 1 (0 previous): No previous order so no loyalty discount
        Order order1 = controller.createOrder(user, pizzeria);
        order1.addDish(margherita, 1);
        assertEquals(10, order1.getOrderItems().getFirst().getTotalPrice());
        validate(order1);
        controller.processOrder(user, order1);

        // Orders 2-10 (1-9 previous): loyalty doesn't apply
        for (int i = 1; i <= 9; i++) {
            Order order = controller.createOrder(user, pizzeria);
            order.addDish(margherita, 1); // 12 * 90% = 10.8 -> 10
            assertEquals(10, order.getOrderItems().getFirst().getTotalPrice());
            validate(order);
            controller.processOrder(user, order);
        }

        // Order 11 (10 previous): 10 % 10 == 0, loyalty applies again: 10% + 20% = 30%
        Order order11 = controller.createOrder(user, pizzeria);
        order11.addDish(margherita, 1); // 12 * 70% = 8.4 -> 8
        assertEquals(8, order11.getOrderItems().getFirst().getTotalPrice());
    }

    // an empty order gets no recommendation and the strategy is not even asked
    @Test
    void testGetRecommendationsEmptyOrder() {
        App app = mock(App.class);
        RecommendationStrategy strategy = mock(RecommendationStrategy.class);
        when(app.getRecommendationStrategy()).thenReturn(strategy);
        OrderController controller = new OrderController(app);
        UserProfile user = new UserManager().factory().createUser("test", new Location("Nice", "foo", 1));
        Restaurant restaurant = new Restaurant("Test", RestaurantType.RESTAURANT, new Location("Nice", "foo", 1));

        assertTrue(controller.getRecommendations(controller.createOrder(user, restaurant)).isEmpty());
        verifyNoInteractions(strategy);
    }

    // a non-empty order is delegated to the RecommendationStrategy
    @Test
    void testGetRecommendationsDelegatesToStrategy() {
        App app = mock(App.class);
        RecommendationStrategy strategy = mock(RecommendationStrategy.class);
        when(app.getRecommendationStrategy()).thenReturn(strategy);
        OrderController controller = new OrderController(app);
        UserProfile user = new UserManager().factory().createUser("test", new Location("Nice", "foo", 1));
        Restaurant restaurant = new Restaurant("Test", RestaurantType.RESTAURANT, new Location("Nice", "foo", 1));
        Order order = controller.createOrder(user, restaurant);
        order.addDish(margherita, 1);
        when(strategy.suggest(order)).thenReturn(List.of(calzone));

        assertEquals(List.of(calzone), controller.getRecommendations(order));
        verify(strategy).suggest(order);
    }

    @Test
    void testSuccessfulOrderReservesFixedSlotCapacity() {
        LocalDateTime evaluationTime = LocalDate.of(2026, 10, 12).atTime(12, 0);
        TimeSlot timeSlot = new TimeSlot(evaluationTime, evaluationTime.plusMinutes(30));
        Restaurant fixedSlotRestaurant = restaurantWithPolicy(new FixedSlotCapacityPolicy(Map.of(timeSlot, 3)));
        OrderController controller = new OrderController(appWithPaymentResult(true));
        Order order = controller.createOrder(userProfile, fixedSlotRestaurant);
        order.addDish(margherita, 2);

        validate(order);
        controller.processOrder(userProfile, order, evaluationTime);

        assertEquals(timeSlot.endTime(), order.getPreparationTime());
        assertEquals(2, fixedSlotRestaurant.getPreparationSchedule().countDishesInFixedSlot(timeSlot));
    }

    @Test
    void testSuccessfulOrderReservesWorkloadCapacity() {
        LocalDateTime evaluationTime = LocalDate.of(2026, 10, 12).atTime(12, 0);
        Restaurant workloadRestaurant = restaurantWithPolicy(new WorkloadCapacityPolicy());
        OrderController controller = new OrderController(appWithPaymentResult(true));
        Order order = controller.createOrder(userProfile, workloadRestaurant);
        order.addDish(margherita, 2);

        validate(order);
        controller.processOrder(userProfile, order, evaluationTime);

        assertEquals(evaluationTime.plusMinutes(1), order.getPreparationTime());
        assertEquals(2, workloadRestaurant.getPreparationSchedule().getScheduledUnitCount(order.getOrderItems().getFirst()));
        assertEquals(1, workloadRestaurant.getPreparationSchedule().getCookSchedule(1).size());
    }

    @Test
    void testFailedPaymentDoesNotReserveCapacity() {
        LocalDateTime evaluationTime = LocalDate.of(2026, 10, 12).atTime(12, 0);
        TimeSlot timeSlot = new TimeSlot(evaluationTime, evaluationTime.plusMinutes(30));
        Restaurant fixedSlotRestaurant = restaurantWithPolicy(new FixedSlotCapacityPolicy(Map.of(timeSlot, 3)));
        OrderController controller = new OrderController(appWithPaymentResult(false));
        Order order = controller.createOrder(userProfile, fixedSlotRestaurant);
        order.addDish(margherita, 2);

        validate(order);
        controller.processOrder(userProfile, order, evaluationTime);

        assertNull(order.getPreparationTime());
        assertTrue(fixedSlotRestaurant.getPreparationSchedule().isEmpty());
    }

    @Test
    void testFailedPaymentCalculatesCapacityWithoutReservingIt() {
        App app = appWithPaymentResult(false);
        OrderController controller = new OrderController(app);
        Restaurant restaurant = mock(Restaurant.class);
        Order order = controller.createOrder(userProfile, restaurant);
        LocalDateTime evaluationTime = LocalDate.of(2026, 10, 12).atTime(12, 0);
        order.addDish(margherita, 1);
        when(restaurant.getCapacityPolicy()).thenReturn(mock(CapacityPolicy.class));

        validate(order);
        controller.processOrder(userProfile, order, evaluationTime);

        verify(restaurant).getPreparationTime(order, evaluationTime);
        verify(restaurant, never()).reservePreparation(any(Order.class), any(LocalDateTime.class));
        assertNull(order.getPreparationTime());
    }

    private Restaurant restaurantWithPolicy(CapacityPolicy capacityPolicy) {
        Restaurant configuredRestaurant = new Restaurant("PolyPizza", RestaurantType.RESTAURANT, new Location("Caluire-et-Cuire", "Rue de l'Oratoire", 0, 45.784258, 4.840034));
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

    private static final Location CAMPUS = new Location("Caluire-et-Cuire", "Rue de l'Oratoire", 0, 45.784258, 4.840034);

    private void validate(Order order) {
        order.setDeliveryTime(LocalTime.of(12, 30));
        order.setDeliveryLocation(CAMPUS);
        order.validate();
    }

    private OrderController controllerWith(DeliveryService deliveryService) {
        App app = mock(App.class);
        when(app.getDeliveryService()).thenReturn(deliveryService);
        return new OrderController(app);
    }

    @Test
    void testAvailableDeliveryTimesComeFromTheDeliveryService() {
        DeliveryService deliveryService = mock(DeliveryService.class);
        LocalDateTime evaluationTime = LocalDateTime.of(2026, 11, 2, 11, 0);
        when(deliveryService.getAvailableSlots(pizzeria, CAMPUS, evaluationTime)).thenReturn(List.of(LocalTime.of(12, 30)));
        Order order = new Order(pizzeria);
        order.addDish(margherita, 1);
        order.setDeliveryLocation(CAMPUS);

        List<LocalTime> times = controllerWith(deliveryService).getAvailableDeliveryTimes(order, evaluationTime);

        assertEquals(List.of(LocalTime.of(12, 30)), times);
    }

    @Test
    void testAvailableDeliveryTimesNeedTheDeliveryLocation() {
        DeliveryService deliveryService = mock(DeliveryService.class);
        OrderController controller = controllerWith(deliveryService);
        Order order = new Order(pizzeria);
        order.addDish(margherita, 1);
        LocalDateTime evaluationTime = LocalDateTime.of(2026, 11, 2, 11, 0);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> controller.getAvailableDeliveryTimes(order, evaluationTime));

        assertEquals("Choose the delivery location before the delivery time", exception.getMessage());
        verifyNoInteractions(deliveryService);
    }

    @Test
    void testChooseADeliveryTimeBeforeTheLocationIsRefused() {
        OrderController controller = controllerWith(mock(DeliveryService.class));
        Order order = new Order(pizzeria);
        LocalTime time = LocalTime.of(12, 30);
        LocalDateTime evaluationTime = LocalDateTime.of(2026, 11, 2, 11, 0);

        assertThrows(IllegalStateException.class, () -> controller.chooseDeliveryTime(order, time, evaluationTime));
        assertNull(order.getDeliveryTime());
    }

    @Test
    void testAvailableDeliveryTimesStartAfterThePreparationTime() {
        DeliveryService deliveryService = mock(DeliveryService.class);
        CapacityPolicy capacityPolicy = mock(CapacityPolicy.class);
        LocalDateTime evaluationTime = LocalDateTime.of(2026, 11, 2, 11, 0);
        LocalDateTime readyAt = LocalDateTime.of(2026, 11, 2, 12, 15);
        pizzeria.setCapacityPolicy(capacityPolicy);
        Order order = new Order(pizzeria);
        order.addDish(margherita, 1);
        order.setDeliveryLocation(CAMPUS);
        when(capacityPolicy.getPreparationTime(order, pizzeria, evaluationTime)).thenReturn(readyAt);

        controllerWith(deliveryService).getAvailableDeliveryTimes(order, evaluationTime);

        verify(deliveryService).getAvailableSlots(pizzeria, CAMPUS, readyAt);
        verify(capacityPolicy, never()).reservePreparation(any(), any(), any());
    }

    @Test
    void testChooseAnAvailableDeliveryTime() {
        DeliveryService deliveryService = mock(DeliveryService.class);
        LocalDateTime evaluationTime = LocalDateTime.of(2026, 11, 2, 11, 0);
        when(deliveryService.getAvailableSlots(pizzeria, CAMPUS, evaluationTime)).thenReturn(List.of(LocalTime.of(12, 30), LocalTime.of(13, 0)));
        Order order = new Order(pizzeria);
        order.setDeliveryLocation(CAMPUS);

        controllerWith(deliveryService).chooseDeliveryTime(order, LocalTime.of(13, 0), evaluationTime);

        assertEquals(LocalTime.of(13, 0), order.getDeliveryTime());
    }

    @Test
    void testChooseAnUnavailableDeliveryTimeIsRefused() {
        DeliveryService deliveryService = mock(DeliveryService.class);
        LocalDateTime evaluationTime = LocalDateTime.of(2026, 11, 2, 11, 0);
        when(deliveryService.getAvailableSlots(pizzeria, CAMPUS, evaluationTime)).thenReturn(List.of(LocalTime.of(12, 30)));
        OrderController controller = controllerWith(deliveryService);
        Order order = new Order(pizzeria);
        order.setDeliveryLocation(CAMPUS);
        LocalTime unavailable = LocalTime.of(3, 0);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> controller.chooseDeliveryTime(order, unavailable, evaluationTime));

        assertEquals("This delivery time is not available", exception.getMessage());
        assertNull(order.getDeliveryTime());
    }

    @Test
    void testChooseAPreRecordedDeliveryLocation() {
        DeliveryService deliveryService = mock(DeliveryService.class);
        Location campus = new Location("Caluire-et-Cuire", "Rue de l'Oratoire", 0, 45.784258, 4.840034);
        when(deliveryService.getDeliveryLocations()).thenReturn(List.of(campus));
        Order order = new Order(pizzeria);

        controllerWith(deliveryService).chooseDeliveryLocation(order, campus);

        assertEquals(campus, order.getDeliveryLocation());
    }

    @Test
    void testChooseAnUnknownDeliveryLocationIsRefused() {
        DeliveryService deliveryService = mock(DeliveryService.class);
        when(deliveryService.getDeliveryLocations()).thenReturn(List.of(new Location("Caluire-et-Cuire", "Rue de l'Oratoire", 0, 45.784258, 4.840034)));
        OrderController controller = controllerWith(deliveryService);
        Order order = new Order(pizzeria);
        Location unknown = new Location("Paris", "Rue de Rivoli", 1);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> controller.chooseDeliveryLocation(order, unknown));

        assertEquals("This delivery location is not available", exception.getMessage());
        assertNull(order.getDeliveryLocation());
    }

    private Order orderReadyForValidation(OrderController controller) {
        Order order = new Order(pizzeria);
        order.addDish(margherita, 1);
        controller.chooseDeliveryLocation(order, new Location("Caluire-et-Cuire", "Rue de l'Oratoire", 0, 45.784258, 4.840034));
        controller.chooseDeliveryTime(order, LocalTime.of(12, 30), LocalDateTime.of(2026, 11, 2, 11, 0));
        return order;
    }

    private DeliveryService deliveryServiceWithChoices() {
        DeliveryService deliveryService = mock(DeliveryService.class);
        when(deliveryService.getAvailableSlots(any(), any(), any())).thenReturn(List.of(LocalTime.of(12, 30), LocalTime.of(13, 0)));
        when(deliveryService.getDeliveryLocations()).thenReturn(List.of(new Location("Caluire-et-Cuire", "Rue de l'Oratoire", 0, 45.784258, 4.840034), new Location("Caluire-et-Cuire", "Rue de Margnolles", 0, 45.787870, 4.843133)));
        return deliveryService;
    }

    @Test
    void testValidateACompleteOrder() {
        OrderController controller = controllerWith(deliveryServiceWithChoices());
        Order order = orderReadyForValidation(controller);

        controller.validateOrder(order);

        assertTrue(order.isValidated());
    }

    @Test
    void testANewOrderIsNotValidated() {
        assertFalse(new Order(pizzeria).isValidated());
    }

    @Test
    void testValidateAnEmptyOrderIsRefused() {
        OrderController controller = controllerWith(deliveryServiceWithChoices());
        Order order = new Order(pizzeria);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> controller.validateOrder(order));

        assertEquals("The order must contain at least one dish", exception.getMessage());
        assertFalse(order.isValidated());
    }

    @Test
    void testValidateWithoutDeliveryTimeIsRefused() {
        OrderController controller = controllerWith(deliveryServiceWithChoices());
        Order order = new Order(pizzeria);
        order.addDish(margherita, 1);
        controller.chooseDeliveryLocation(order, new Location("Caluire-et-Cuire", "Rue de l'Oratoire", 0, 45.784258, 4.840034));

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> controller.validateOrder(order));

        assertEquals("A delivery time must be chosen before validation", exception.getMessage());
        assertFalse(order.isValidated());
    }

    @Test
    void testValidateWithoutDeliveryLocationIsRefused() {
        OrderController controller = controllerWith(deliveryServiceWithChoices());
        Order order = new Order(pizzeria);
        order.addDish(margherita, 1);
        order.setDeliveryTime(LocalTime.of(12, 30));

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> controller.validateOrder(order));

        assertEquals("A delivery location must be chosen before validation", exception.getMessage());
        assertFalse(order.isValidated());
    }

    @Test
    void testDeliveryTimeCannotChangeAfterValidation() {
        OrderController controller = controllerWith(deliveryServiceWithChoices());
        Order order = orderReadyForValidation(controller);
        controller.validateOrder(order);
        LocalTime otherTime = LocalTime.of(13, 0);
        LocalDateTime evaluationTime = LocalDateTime.of(2026, 11, 2, 11, 0);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> controller.chooseDeliveryTime(order, otherTime, evaluationTime));

        assertEquals("The delivery details cannot be changed after validation", exception.getMessage());
        assertEquals(LocalTime.of(12, 30), order.getDeliveryTime());
    }

    @Test
    void testDeliveryLocationCannotChangeAfterValidation() {
        OrderController controller = controllerWith(deliveryServiceWithChoices());
        Order order = orderReadyForValidation(controller);
        controller.validateOrder(order);
        Location otherLocation = new Location("Caluire-et-Cuire", "Rue de Margnolles", 0, 45.787870, 4.843133);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> controller.chooseDeliveryLocation(order, otherLocation));

        assertEquals("The delivery details cannot be changed after validation", exception.getMessage());
        assertEquals(new Location("Caluire-et-Cuire", "Rue de l'Oratoire", 0, 45.784258, 4.840034), order.getDeliveryLocation());
    }
}
