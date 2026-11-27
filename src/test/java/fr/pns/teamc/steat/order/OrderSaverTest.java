package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.delivery.DeliveryEvent;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.DeliveryStatus;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.user.UserManager;
import fr.pns.teamc.steat.user.UserProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class OrderSaverTest {

    private OrderSaver orderSaver;
    private UserProfile userProfile;
    private Order order;
    private final Location location = new Location("Nice", "Avenue Valrose", 28);
    private final DeliveryInfos firstDelivery = new DeliveryInfos(LocalTime.of(12, 0), location, "D1");
    private final DeliveryInfos secondDelivery = new DeliveryInfos(LocalTime.of(12, 0), location, "D2");

    @BeforeEach
    void setUp() {
        orderSaver = new OrderSaver();
        userProfile = new UserManager().factory().createUser("Thomas", new Location("Nice", "foo", 1));
        Restaurant restaurant = new Restaurant("Test", new Location("Nice", "foo", 1));
        order = new OrderController(mock(App.class)).createOrder(userProfile, restaurant);
        order.addDish(new Dish("Margherita", 12, "Tomato, mozzarella, basil"), 1);
    }

    private DeliveryStatus statusOf(String deliveryId) {
        return orderSaver.getOrders(userProfile)
                .filter(o -> o.deliveryInfos().deliveryId().equals(deliveryId))
                .findFirst()
                .orElseThrow()
                .deliveryStatus();
    }

    @Test
    void testSavedOrderIsPending() {
        orderSaver.saveOrder(order, firstDelivery, userProfile);

        assertEquals(DeliveryStatus.PENDING, statusOf("D1"));
    }

    @Test
    void populateInitializesAnEmptySaverOnlyOnce() {
        var sample = new fr.pns.teamc.steat.order.OrderInfos(firstDelivery, order.getOrderItems(),
                userProfile, order.getRestaurant(), DeliveryStatus.IN_PROGRESS);
        orderSaver.populate(List.of(sample));
        orderSaver.populate(List.of(sample));
        assertEquals(List.of(sample), orderSaver.getOrders(userProfile).toList());
    }

    @Test
    void testUpdateChangesStatusToInProgress() {
        orderSaver.saveOrder(order, firstDelivery, userProfile);

        orderSaver.onDeliveryUpdate(new DeliveryEvent(firstDelivery, null, DeliveryStatus.IN_PROGRESS));

        assertEquals(DeliveryStatus.IN_PROGRESS, statusOf("D1"));
    }

    @Test
    void testUpdateChangesStatusToSuccess() {
        orderSaver.saveOrder(order, firstDelivery, userProfile);

        orderSaver.onDeliveryUpdate(new DeliveryEvent(firstDelivery, LocalTime.of(12, 10), DeliveryStatus.SUCCESS));

        assertEquals(DeliveryStatus.SUCCESS, statusOf("D1"));
    }

    @Test
    void testFailureChangesStatusToFailed() {
        orderSaver.saveOrder(order, firstDelivery, userProfile);

        orderSaver.onDeliveryFailure(new DeliveryEvent(firstDelivery, LocalTime.of(12, 10), DeliveryStatus.FAILED));

        assertEquals(DeliveryStatus.FAILED, statusOf("D1"));
    }

    @Test
    void testUpdateOnlyChangesMatchingOrder() {
        orderSaver.saveOrder(order, firstDelivery, userProfile);
        orderSaver.saveOrder(order, secondDelivery, userProfile);

        orderSaver.onDeliveryUpdate(new DeliveryEvent(secondDelivery, LocalTime.of(12, 5), DeliveryStatus.SUCCESS));

        assertEquals(DeliveryStatus.PENDING, statusOf("D1"));
        assertEquals(DeliveryStatus.SUCCESS, statusOf("D2"));
    }

    @Test
    void testUpdateForUnknownDeliveryChangesNothing() {
        orderSaver.saveOrder(order, firstDelivery, userProfile);
        DeliveryInfos unknown = new DeliveryInfos(LocalTime.of(13, 0), location, "D99");

        orderSaver.onDeliveryUpdate(new DeliveryEvent(unknown, LocalTime.of(13, 5), DeliveryStatus.SUCCESS));

        assertEquals(DeliveryStatus.PENDING, statusOf("D1"));
    }

    @Test
    void testUpdateKeepsOrderContent() {
        orderSaver.saveOrder(order, firstDelivery, userProfile);

        orderSaver.onDeliveryUpdate(new DeliveryEvent(firstDelivery, LocalTime.of(12, 10), DeliveryStatus.SUCCESS));

        List<OrderInfos> orders = orderSaver.getOrders(userProfile).toList();
        assertEquals(1, orders.size());
        assertEquals(order.getOrderItems(), orders.get(0).kart());
        assertEquals(firstDelivery, orders.get(0).deliveryInfos());
        assertEquals(userProfile, orders.get(0).userProfile());
    }
}
