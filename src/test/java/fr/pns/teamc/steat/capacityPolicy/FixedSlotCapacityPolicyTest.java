package fr.pns.teamc.steat.capacityPolicy;

import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.catalog.RestaurantType;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class FixedSlotCapacityPolicyTest {

    private Restaurant restaurant;
    private LocalDate monday;
    private TimeSlot firstSlot;
    private TimeSlot secondSlot;

    @BeforeEach
    void setUp() {
        restaurant = new Restaurant("PolyPizza", RestaurantType.RESTAURANT, mock(Location.class));
        restaurant.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2)));
        monday = LocalDate.of(2026, 10, 12);
        firstSlot = new TimeSlot(monday.atTime(12, 0), monday.atTime(12, 30));
        secondSlot = new TimeSlot(monday.atTime(12, 30), monday.atTime(13, 0));
    }

    @Test
    void testAvailableFixedSlotReturnsItsEndTime() {
        FixedSlotCapacityPolicy policy = policyWithCapacities(3, 3);
        restaurant.setCapacityPolicy(policy);

        assertEquals(firstSlot.endTime(), restaurant.getPreparationTime(orderWithDishes(2), monday.atTime(12, 0)));
    }

    @Test
    void testExactRemainingCapacityIsAccepted() {
        FixedSlotCapacityPolicy policy = policyWithCapacities(3, 3);
        restaurant.addOrderToFixedSlot(firstSlot, orderWithDishes(1));
        restaurant.setCapacityPolicy(policy);

        assertEquals(firstSlot.endTime(), restaurant.getPreparationTime(orderWithDishes(2), monday.atTime(12, 0)));
    }

    @Test
    void testFollowingSlotIsUsedWhenFirstSlotIsFull() {
        FixedSlotCapacityPolicy policy = policyWithCapacities(3, 3);
        restaurant.addOrderToFixedSlot(firstSlot, orderWithDishes(3));
        restaurant.setCapacityPolicy(policy);

        assertEquals(secondSlot.endTime(), restaurant.getPreparationTime(orderWithDishes(1), monday.atTime(12, 0)));
    }

    @Test
    void testPolicyCountsDishesInsteadOfOrders() {
        FixedSlotCapacityPolicy policy = policyWithCapacities(3, 3);
        restaurant.addOrderToFixedSlot(firstSlot, orderWithDishes(2));
        restaurant.setCapacityPolicy(policy);

        assertEquals(secondSlot.endTime(), restaurant.getPreparationTime(orderWithDishes(2), monday.atTime(12, 0)));
    }

    @Test
    void testConfiguredSlotsAreEvaluatedChronologically() {
        Map<TimeSlot, Integer> capacities = new HashMap<>();
        capacities.put(secondSlot, 3);
        capacities.put(firstSlot, 3);
        FixedSlotCapacityPolicy policy = new FixedSlotCapacityPolicy(capacities);
        restaurant.setCapacityPolicy(policy);

        assertEquals(firstSlot.endTime(), restaurant.getPreparationTime(orderWithDishes(1), monday.atTime(12, 0)));
    }

    @Test
    void testClosedSlotIsIgnored() {
        TimeSlot closedSlot = new TimeSlot(monday.atTime(10, 0), monday.atTime(10, 30));
        FixedSlotCapacityPolicy policy = new FixedSlotCapacityPolicy(Map.of(closedSlot, 3, firstSlot, 3));
        restaurant.setCapacityPolicy(policy);

        assertEquals(firstSlot.endTime(), restaurant.getPreparationTime(orderWithDishes(1), monday.atTime(12, 0)));
    }

    @Test
    void testSlotThatAlreadyStartedIsIgnored() {
        restaurant.setCapacityPolicy(policyWithCapacities(3, 3));

        assertEquals(secondSlot.endTime(), restaurant.getPreparationTime(orderWithDishes(1), monday.atTime(12, 10)));
    }

    @Test
    void testAvailableSlotMoreThanTwoHoursAwayIsReturned() {
        restaurant.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(15, 0), 2)));
        TimeSlot lateSlot = new TimeSlot(monday.atTime(14, 0), monday.atTime(14, 30));
        restaurant.setCapacityPolicy(new FixedSlotCapacityPolicy(Map.of(lateSlot, 3)));

        assertEquals(lateSlot.endTime(), restaurant.getPreparationTime(orderWithDishes(1), monday.atTime(12, 0)));
    }

    @Test
    void testNoAvailableSlotThrowsException() {
        FixedSlotCapacityPolicy policy = policyWithCapacities(1, 1);
        restaurant.addOrderToFixedSlot(firstSlot, orderWithDishes(1));
        restaurant.addOrderToFixedSlot(secondSlot, orderWithDishes(1));
        restaurant.setCapacityPolicy(policy);

        assertThrows(IllegalStateException.class, () -> restaurant.getPreparationTime(orderWithDishes(1), monday.atTime(12, 0)));
    }

    @Test
    void testCalculatingPreparationTimeDoesNotReserveCapacity() {
        FixedSlotCapacityPolicy policy = policyWithCapacities(3, 3);
        Order order = orderWithDishes(2);
        restaurant.setCapacityPolicy(policy);

        restaurant.getPreparationTime(order, monday.atTime(12, 0));

        assertTrue(restaurant.getPreparationSchedule().isEmpty());
    }

    @Test
    void testCapacityConfigurationIsDefensivelyCopied() {
        Map<TimeSlot, Integer> capacities = new HashMap<>();
        capacities.put(firstSlot, 3);
        FixedSlotCapacityPolicy policy = new FixedSlotCapacityPolicy(capacities);
        capacities.clear();

        assertEquals(Map.of(firstSlot, 3), policy.getCapacitiesBySlot());
        assertThrows(UnsupportedOperationException.class, () -> policy.getCapacitiesBySlot().put(secondSlot, 3));
    }

    @Test
    void testInvalidCapacityConfigurationIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new FixedSlotCapacityPolicy(null));
        assertThrows(IllegalArgumentException.class, () -> new FixedSlotCapacityPolicy(Map.of()));
        assertThrows(IllegalArgumentException.class, () -> new FixedSlotCapacityPolicy(Map.of(firstSlot, 0)));
        assertThrows(IllegalArgumentException.class, () -> new FixedSlotCapacityPolicy(Map.of(firstSlot, -1)));
    }

    @Test
    void testInvalidPreparationRequestIsRejected() {
        FixedSlotCapacityPolicy policy = policyWithCapacities(3, 3);

        assertThrows(IllegalArgumentException.class, () -> policy.getPreparationTime(null, restaurant, monday.atTime(12, 0)));
        assertThrows(IllegalArgumentException.class, () -> policy.getPreparationTime(new Order(restaurant), restaurant, monday.atTime(12, 0)));
        assertThrows(IllegalArgumentException.class, () -> policy.getPreparationTime(orderWithDishes(1), null, monday.atTime(12, 0)));
        assertThrows(IllegalArgumentException.class, () -> policy.getPreparationTime(orderWithDishes(1), restaurant, null));
    }

    private FixedSlotCapacityPolicy policyWithCapacities(int firstCapacity, int secondCapacity) {
        return new FixedSlotCapacityPolicy(Map.of(firstSlot, firstCapacity, secondSlot, secondCapacity));
    }

    private Order orderWithDishes(int amount) {
        Order order = new Order(restaurant);
        order.addDish(new Dish("Margherita", 12, "Tomato and mozzarella", 20), amount);
        return order;
    }
}
