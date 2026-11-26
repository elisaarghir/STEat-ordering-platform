package fr.pns.teamc.steat.server;

import fr.pns.teamc.steat.app.Session;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.delivery.DeliveryFailureStatus;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.DeliveryStatus;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.order.OrderInfos;
import fr.pns.teamc.steat.user.UserProfile;

import java.time.LocalTime;
import java.util.List;
import java.util.logging.Logger;

public final class DemoHistory {

    private static final Logger logger = Logger.getLogger("DemoHistory");
    private static final int MAX_PAYMENT_TRIES = 20;

    record PastDelivery(String student, String restaurant, DeliveryStatus status, DeliveryFailureStatus reason) {}

    static final List<PastDelivery> PAST_DELIVERIES = List.of(
            new PastDelivery("Bob", "Pasta Palace", DeliveryStatus.SUCCESS, null),
            new PastDelivery("Diana", "Burger Kung", DeliveryStatus.SUCCESS, null),
            new PastDelivery("Ethan", "Falafel", DeliveryStatus.FAILED, DeliveryFailureStatus.CLIENT_NOT_FOUND),
            new PastDelivery("Gabriel", "Pasta Palace", DeliveryStatus.SUCCESS, null),
            new PastDelivery("Hannah", "Burger Kung", DeliveryStatus.SUCCESS, null),
            new PastDelivery("Ivan", "Falafel", DeliveryStatus.SUCCESS, null),
            new PastDelivery("Bob", "Burger Kung", DeliveryStatus.FAILED, DeliveryFailureStatus.DELIVERY_POINT_UNREACHABLE),
            new PastDelivery("Diana", "Falafel", DeliveryStatus.SUCCESS, null),
            new PastDelivery("Ethan", "Pasta Palace", DeliveryStatus.SUCCESS, null)
    );

    private DemoHistory() {}

    public static void load(Session session) {
        int loaded = 0;
        for (PastDelivery past : PAST_DELIVERIES) {
            if (deliver(session, past)) {
                loaded++;
            }
        }
        logger.info("Demo history loaded: " + loaded + " past deliveries");
    }

    private static boolean deliver(Session session, PastDelivery past) {
        UserProfile student = session.getUserManager().getUsers()
                .filter(user -> user.name().equals(past.student()))
                .findFirst().orElse(null);
        Restaurant restaurant = session.getCatalogService().getRestaurant(past.restaurant());
        Dish dish = restaurant == null ? null : restaurant.getDishes().findFirst().orElse(null);
        if (student == null || dish == null) {
            logger.warning("Demo history: " + past.student() + " cannot order at " + past.restaurant());
            return false;
        }

        Order order = session.order(student, restaurant);
        order.addDish(dish, 1);
        List<LocalTime> times = session.getAvailableDeliveryTimes(order);
        if (times.isEmpty()) {
            logger.warning("Demo history: no delivery time left today");
            return false;
        }
        LocalTime time = times.get(0);
        session.chooseDeliveryTime(order, time);
        session.chooseDeliveryLocation(order, session.getDeliveryLocations().get(0));
        session.validateOrder(order);

        if (!pay(session, student, order)) {
            logger.warning("Demo history: the payment of " + past.student() + " was always refused");
            return false;
        }

        DeliveryInfos infos = lastDelivery(session, student);
        LocalTime arrival = past.status() == DeliveryStatus.SUCCESS ? time.minusMinutes(5) : null;
        session.getDeliveryService().reportDelivery(infos.deliveryId(), past.status(), arrival, past.reason());
        return true;
    }

    private static boolean pay(Session session, UserProfile student, Order order) {
        for (int i = 0; i < MAX_PAYMENT_TRIES; i++) {
            if (session.completeOrder(student, order)) {
                return true;
            }
        }
        return false;
    }

    private static DeliveryInfos lastDelivery(Session session, UserProfile student) {
        return session.getPreviousOrders(student)
                .reduce((first, second) -> second)
                .map(OrderInfos::deliveryInfos)
                .orElseThrow();
    }
}
