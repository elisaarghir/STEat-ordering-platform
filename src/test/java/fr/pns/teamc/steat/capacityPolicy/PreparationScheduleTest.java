package fr.pns.teamc.steat.capacityPolicy;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.order.OrderItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class PreparationScheduleTest {

    private PreparationSchedule schedule;
    private Order firstOrder;
    private Order secondOrder;
    private OrderItem pizza;
    private OrderItem burger;
    private OrderItem salad;
    private LocalDateTime startTime;

    @BeforeEach
    void setUp() {
        schedule = new PreparationSchedule(2);
        OrderController orderController = new OrderController(mock(App.class));
        Restaurant restaurant = mock(Restaurant.class);

        firstOrder = orderController.createOrder(restaurant);
        firstOrder.addDish(new Dish("Pizza", 12, "", 20), 2);
        firstOrder.addDish(new Dish("Burger", 10, "", 30), 1);
        pizza = firstOrder.getOrderItems().get(0);
        burger = firstOrder.getOrderItems().get(1);

        secondOrder = orderController.createOrder(restaurant);
        secondOrder.addDish(new Dish("Salad", 8, "", 10), 1);
        salad = secondOrder.getOrderItems().getFirst();

        startTime = LocalDateTime.of(2026, 10, 12, 12, 0);
    }

    @Test
    void testScheduleCreatesOneMapPerCook() {
        assertEquals(2, schedule.getNumberOfCooks());
        assertTrue(schedule.isEmpty());
        assertTrue(schedule.getCookSchedule(0).isEmpty());
        assertTrue(schedule.getCookSchedule(1).isEmpty());
    }

    @Test
    void testInvalidNumberOfCooksIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new PreparationSchedule(0));
        assertThrows(IllegalArgumentException.class, () -> new PreparationSchedule(-1));
    }

    @Test
    void testPreparationCanBeAddedToCookSchedule() {
        TimeSlot timeSlot = slot(0, 20);

        schedule.addPreparation(0, timeSlot, pizza);

        assertEquals(Map.of(timeSlot, pizza), schedule.getCookSchedule(0));
        assertEquals(1, schedule.getScheduledUnitCount(pizza));
    }

    @Test
    void testSeveralUnitsOfSameOrderItemCanBePreparedInParallel() {
        TimeSlot timeSlot = slot(0, 20);

        schedule.addPreparation(0, timeSlot, pizza);
        schedule.addPreparation(1, timeSlot, pizza);

        assertEquals(2, schedule.getScheduledUnitCount(pizza));
    }

    @Test
    void testMoreUnitsThanOrderedCannotBeScheduled() {
        schedule.addPreparation(0, slot(0, 20), pizza);
        schedule.addPreparation(1, slot(0, 20), pizza);

        assertThrows(IllegalArgumentException.class, () -> schedule.addPreparation(0, slot(20, 40), pizza));
    }

    @Test
    void testOrderItemNotContainedInItsOrderIsRejected() {
        OrderItem unattachedItem = new OrderItem(firstOrder, pizza.dish(), 1);

        assertThrows(IllegalArgumentException.class, () -> schedule.addPreparation(0, slot(0, 20), unattachedItem));
    }

    @Test
    void testOverlappingPreparationsForSameCookAreRejected() {
        schedule.addPreparation(0, slot(0, 20), pizza);

        assertThrows(IllegalArgumentException.class, () -> schedule.addPreparation(0, slot(10, 30), salad));
    }

    @Test
    void testDifferentCooksCanPrepareAtSameTime() {
        TimeSlot timeSlot = slot(0, 20);

        schedule.addPreparation(0, timeSlot, pizza);
        schedule.addPreparation(1, timeSlot, salad);

        assertFalse(schedule.isEmpty());
        assertEquals(List.of(pizza, salad), schedule.getPreparationsOverlapping(timeSlot));
    }

    @Test
    void testAdjacentPreparationsCanUseSameCook() {
        TimeSlot pizzaSlot = slot(0, 20);
        TimeSlot saladSlot = slot(20, 30);

        schedule.addPreparation(0, pizzaSlot, pizza);
        schedule.addPreparation(0, saladSlot, salad);

        assertEquals(Map.of(pizzaSlot, pizza, saladSlot, salad), schedule.getCookSchedule(0));
    }

    @Test
    void testCookAvailabilityCanBeChecked() {
        schedule.addPreparation(0, slot(0, 20), pizza);

        assertFalse(schedule.isCookAvailable(0, slot(10, 30)));
        assertTrue(schedule.isCookAvailable(0, slot(20, 30)));
        assertTrue(schedule.isCookAvailable(1, slot(10, 30)));
    }

    @Test
    void testCookScheduleCannotBeModifiedFromOutside() {
        Map<TimeSlot, OrderItem> cookSchedule = schedule.getCookSchedule(0);

        assertThrows(UnsupportedOperationException.class, () -> cookSchedule.put(slot(0, 20), pizza));
    }

    @Test
    void testUnknownCookIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> schedule.getCookSchedule(-1));
        assertThrows(IllegalArgumentException.class, () -> schedule.getCookSchedule(2));
    }

    @Test
    void testCookCanBeAdded() {
        schedule.addCook();

        assertEquals(3, schedule.getNumberOfCooks());
        assertTrue(schedule.getCookSchedule(2).isEmpty());
    }

    @Test
    void testFixedSlotCountsDishAmountsInsteadOfOrders() {
        TimeSlot fixedSlot = slot(0, 30);

        schedule.addOrderToFixedSlot(fixedSlot, firstOrder);

        assertEquals(List.of(pizza, burger), schedule.getFixedSlotPreparations(fixedSlot));
        assertEquals(3, schedule.countDishesInFixedSlot(fixedSlot));
    }

    @Test
    void testSeveralOrdersCanUseSameFixedSlot() {
        TimeSlot fixedSlot = slot(0, 30);

        schedule.addOrderToFixedSlot(fixedSlot, firstOrder);
        schedule.addOrderToFixedSlot(fixedSlot, secondOrder);

        assertEquals(4, schedule.countDishesInFixedSlot(fixedSlot));
    }

    @Test
    void testFixedSlotDoesNotAssignCooks() {
        schedule.addOrderToFixedSlot(slot(0, 30), firstOrder);

        assertTrue(schedule.getCookSchedule(0).isEmpty());
        assertTrue(schedule.getCookSchedule(1).isEmpty());
        assertFalse(schedule.isEmpty());
    }

    @Test
    void testOrderCannotBeAddedToFixedSlotTwice() {
        schedule.addOrderToFixedSlot(slot(0, 30), firstOrder);

        assertThrows(IllegalArgumentException.class, () -> schedule.addOrderToFixedSlot(slot(30, 60), firstOrder));
    }

    @Test
    void testOrderCannotUseFixedAndWorkloadSchedulesAtSameTime() {
        schedule.addPreparation(0, slot(0, 20), pizza);

        assertThrows(IllegalArgumentException.class, () -> schedule.addOrderToFixedSlot(slot(0, 30), firstOrder));

        schedule.addOrderToFixedSlot(slot(0, 30), secondOrder);

        assertThrows(IllegalArgumentException.class, () -> schedule.addPreparation(1, slot(0, 10), salad));
    }

    @Test
    void testEmptyOrderCannotBeAddedToFixedSlot() {
        Order emptyOrder = new OrderController(mock(App.class)).createOrder(firstOrder.getRestaurant());

        assertThrows(IllegalArgumentException.class, () -> schedule.addOrderToFixedSlot(slot(0, 30), emptyOrder));
    }

    @Test
    void testFixedSlotPreparationsCannotBeModifiedFromOutside() {
        TimeSlot fixedSlot = slot(0, 30);
        schedule.addOrderToFixedSlot(fixedSlot, firstOrder);

        List<OrderItem> preparations = schedule.getFixedSlotPreparations(fixedSlot);

        assertThrows(UnsupportedOperationException.class, () -> preparations.add(salad));
    }

    @Test
    void testUnknownFixedSlotIsEmpty() {
        assertTrue(schedule.getFixedSlotPreparations(slot(0, 30)).isEmpty());
        assertEquals(0, schedule.countDishesInFixedSlot(slot(0, 30)));
    }

    @Test
    void testFixedSlotPreparationsCanBeReturnedForOverlappingPeriod() {
        schedule.addOrderToFixedSlot(slot(0, 30), firstOrder);

        assertEquals(List.of(pizza, burger), schedule.getPreparationsOverlapping(slot(15, 45)));
    }

    @Test
    void testFixedOrderCompletionTimeIsEndOfSlot() {
        schedule.addOrderToFixedSlot(slot(0, 30), firstOrder);

        assertEquals(startTime.plusMinutes(30), schedule.getOrderCompletionTime(firstOrder));
    }

    @Test
    void testOrderCompletionTimeIsEndOfLastPreparation() {
        schedule.addPreparation(0, slot(0, 20), pizza);
        schedule.addPreparation(1, slot(0, 30), burger);

        assertEquals(startTime.plusMinutes(30), schedule.getOrderCompletionTime(firstOrder));
    }

    @Test
    void testCompletionTimeOfUnscheduledOrderIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> schedule.getOrderCompletionTime(firstOrder));
    }

    @Test
    void testNullValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> schedule.addPreparation(0, null, pizza));
        assertThrows(IllegalArgumentException.class, () -> schedule.addPreparation(0, slot(0, 20), null));
        assertThrows(IllegalArgumentException.class, () -> schedule.addOrderToFixedSlot(null, firstOrder));
        assertThrows(IllegalArgumentException.class, () -> schedule.addOrderToFixedSlot(slot(0, 20), null));
        assertThrows(IllegalArgumentException.class, () -> schedule.getFixedSlotPreparations(null));
        assertThrows(IllegalArgumentException.class, () -> schedule.getPreparationsOverlapping(null));
        assertThrows(IllegalArgumentException.class, () -> schedule.getScheduledUnitCount(null));
        assertThrows(IllegalArgumentException.class, () -> schedule.getOrderCompletionTime(null));
    }

    private TimeSlot slot(int startMinute, int endMinute) {
        return new TimeSlot(startTime.plusMinutes(startMinute), startTime.plusMinutes(endMinute));
    }
}
