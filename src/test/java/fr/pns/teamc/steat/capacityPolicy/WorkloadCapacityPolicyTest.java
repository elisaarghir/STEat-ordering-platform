package fr.pns.teamc.steat.capacityPolicy;

import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.catalog.RestaurantType;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.order.OrderItem;
import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class WorkloadCapacityPolicyTest {

    private Restaurant restaurant;
    private LocalDate monday;

    @BeforeEach
    void setUp() {
        restaurant = new Restaurant("PolyPizza", RestaurantType.RESTAURANT, mock(Location.class));
        monday = LocalDate.of(2026, 10, 12);
        restaurant.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2), new OpeningHours(LocalTime.of(18, 0), LocalTime.of(22, 0), 3)));
        restaurant.setCapacityPolicy(new WorkloadCapacityPolicy());
    }

    @Test
    void testFirstAvailableCookIsSelected() {
        addExistingPreparation(0, 20);
        addExistingPreparation(1, 10);
        assertEquals(monday.atTime(12, 25), restaurant.getPreparationTime(orderWithDishes("Calzone", 15, 1), monday.atTime(12, 0)));
    }

    @Test
    void testSeveralCooksPrepareDishUnitsInParallel() {
        assertEquals(monday.atTime(12, 20), restaurant.getPreparationTime(orderWithDishes("Margherita", 20, 2), monday.atTime(12, 0)));
    }

    @Test
    void testSeveralDifferentDishesCanBePreparedInParallel() {
        Order order = orderWithDishes("Margherita", 20, 1);
        order.addDish(new Dish("Tiramisu", 7, "Coffee dessert", 10), 1);
        assertEquals(monday.atTime(12, 20), restaurant.getPreparationTime(order, monday.atTime(12, 0)));
    }

    @Test
    void testPreparationCannotStartBeforeEvaluationTime() {
        assertEquals(monday.atTime(12, 25), restaurant.getPreparationTime(orderWithDishes("Calzone", 15, 1), monday.atTime(12, 10)));
    }

    @Test
    void testNextOpeningPeriodIsUsedWhenOrderCannotFinishBeforeClosing() {
        restaurant.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2), new OpeningHours(LocalTime.of(14, 30), LocalTime.of(16, 0), 2)));

        assertEquals(monday.atTime(14, 45), restaurant.getPreparationTime(orderWithDishes("Calzone", 15, 1), monday.atTime(13, 50)));
    }

    @Test
    void testNextOpeningPeriodIsUsedWhenRestaurantIsClosed() {
        assertEquals(monday.atTime(18, 15), restaurant.getPreparationTime(orderWithDishes("Calzone", 15, 1), monday.atTime(17, 0)));
    }

    @Test
    void testEachOpeningPeriodUsesItsOwnNumberOfCooks() {
        Order order = orderWithDishes("Margherita", 30, 2);
        assertEquals(monday.atTime(12, 30), restaurant.getPreparationTime(order, monday.atTime(12, 0)));

        Restaurant oneCookRestaurant = new Restaurant("SoloPizza", RestaurantType.RESTAURANT, mock(Location.class));
        oneCookRestaurant.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 1)));
        oneCookRestaurant.setCapacityPolicy(new WorkloadCapacityPolicy());
        Order oneCookOrder = new Order(oneCookRestaurant);
        oneCookOrder.addDish(new Dish("Margherita", 12, "Description", 30), 2);

        assertEquals(monday.atTime(13, 0), oneCookRestaurant.getPreparationTime(oneCookOrder, monday.atTime(12, 0)));
    }

    @Test
    void testCalculatingPreparationTimeDoesNotModifySchedule() {
        restaurant.getPreparationTime(orderWithDishes("Margherita", 20, 2), monday.atTime(12, 0));

        assertTrue(restaurant.getPreparationSchedule().isEmpty());
    }

    @Test
    void testOpeningPeriodMoreThanTwoHoursAwayIsReturned() {
        assertEquals(monday.atTime(18, 15), restaurant.getPreparationTime(orderWithDishes("Calzone", 15, 1), monday.atTime(15, 0)));
    }

    @Test
    void testLongPreparationFittingOpeningPeriodIsAccepted() {
        assertEquals(monday.atTime(14, 0), restaurant.getPreparationTime(orderWithDishes("Banquet", 120, 1), monday.atTime(12, 0)));
    }

    @Test
    void testFollowingWeekIsUsedWhenCurrentOpeningPeriodsArePast() {
        assertEquals(monday.plusWeeks(1).atTime(12, 15), restaurant.getPreparationTime(orderWithDishes("Calzone", 15, 1), monday.atTime(22, 30)));
    }

    @Test
    void testOrderThatCannotFitInAnyOpeningPeriodIsRejected() {
        assertThrows(IllegalStateException.class, () -> restaurant.getPreparationTime(orderWithDishes("Banquet", 500, 1), monday.atTime(12, 0)));
    }

    @Test
    void testInvalidPreparationRequestIsRejected() {
        WorkloadCapacityPolicy policy = new WorkloadCapacityPolicy();
        LocalDateTime evaluationTime = monday.atTime(12, 0);

        assertThrows(IllegalArgumentException.class, () -> policy.getPreparationTime(null, restaurant, evaluationTime));
        assertThrows(IllegalArgumentException.class, () -> policy.getPreparationTime(new Order(restaurant), restaurant, evaluationTime));
        assertThrows(IllegalArgumentException.class, () -> policy.getPreparationTime(orderWithDishes("Calzone", 15, 1), null, evaluationTime));
        assertThrows(IllegalArgumentException.class, () -> policy.getPreparationTime(orderWithDishes("Calzone", 15, 1), restaurant, null));
    }

    private Order orderWithDishes(String name, int preparationTime, int amount) {
        Order order = new Order(restaurant);
        order.addDish(new Dish(name, 12, "Description", preparationTime), amount);
        return order;
    }

    private void addExistingPreparation(int cookIndex, int endMinute) {
        Order order = orderWithDishes("Existing " + cookIndex, 10, 1);
        OrderItem orderItem = order.getOrderItems().getFirst();
        restaurant.addPreparation(cookIndex, new TimeSlot(monday.atTime(12, 0), monday.atTime(12, endMinute)), orderItem);
    }
}
