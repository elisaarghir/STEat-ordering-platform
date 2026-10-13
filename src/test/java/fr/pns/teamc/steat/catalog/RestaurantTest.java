package fr.pns.teamc.steat.catalog;

import fr.pns.teamc.steat.capacityPolicy.CapacityPolicy;
import fr.pns.teamc.steat.capacityPolicy.OpeningHours;
import fr.pns.teamc.steat.capacityPolicy.TimeSlot;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.order.OrderItem;
import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RestaurantTest {

    private Location location;
    private Restaurant restaurant;

    @BeforeEach
    void setUp() {
        location = new Location("Biot", "Route des Colles", 930);
        restaurant = new Restaurant("PolyPizza", RestaurantType.RESTAURANT, location);
    }

    // C5 – a restaurant must be identifiable by its name
    @Disabled("Bug #40: Restaurant accepts a null name")
    @Test
    void testRestaurantWithNullNameIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Restaurant(null, RestaurantType.RESTAURANT, location));
    }

    // C5 – a restaurant must be identifiable by its name
    @Disabled("Bug #40: Restaurant accepts a blank name")
    @Test
    void testRestaurantWithBlankNameIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Restaurant(" ", RestaurantType.RESTAURANT, location));
    }

    // C2.d – every restaurant needs a type of establishment to be filtered
    @Disabled("Bug #40: Restaurant accepts a null type")
    @Test
    void testRestaurantWithNullTypeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Restaurant("PolyPizza", null, location));
    }

    // D1 – the pickup location is required by the delivery service
    @Disabled("Bug #40: Restaurant accepts a null location")
    @Test
    void testRestaurantWithNullLocationIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Restaurant("PolyPizza", RestaurantType.RESTAURANT, null));
    }

    // R3 – only real dishes can be registered
    @Disabled("Bug #39: Restaurant.addDish accepts null")
    @Test
    void testAddingNullDishIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> restaurant.addDish(null));
    }

    // R3 – a dish name must be unique inside a restaurant
    @Disabled("Bug #39: Restaurant accepts two dishes with the same name")
    @Test
    void testAddingDishWithExistingNameIsRejected() {
        restaurant.addDish(new Dish("Margherita", 12, "Tomato, mozzarella, basil"));

        assertThrows(IllegalArgumentException.class, () -> restaurant.addDish(new Dish("Margherita", 9, "Another margherita")));
    }

    // R3 – asking for an unknown dish fails like CatalogService.getRestaurant
    @Disabled("Bug #39: getDish returns null instead of throwing")
    @Test
    void testGetUnknownDishThrows() {
        assertThrows(IllegalArgumentException.class, () -> restaurant.getDish("Calzone"));
    }

    // Design – the name cannot be changed from outside the class
    @Test
    void testNameFieldIsPrivateAndFinal() throws NoSuchFieldException {
        int modifiers = Restaurant.class.getDeclaredField("name").getModifiers();

        assertTrue(Modifier.isPrivate(modifiers));
        assertTrue(Modifier.isFinal(modifiers));
    }

    // R6 – a restaurant initially has a default discount of 0%
    @Test
    void testInitialDiscountIsZero() {
        assertEquals(0, restaurant.getDiscount());
    }

    // R6 – a restaurant can set a discount
    @Test
    void testAddDiscount() {
        restaurant.addDiscount(20);

        assertEquals(20, restaurant.getDiscount());
    }

    // R6 – updating discount overrides previous discount
    @Test
    void testUpdateDiscount() {
        restaurant.addDiscount(10);
        assertEquals(10, restaurant.getDiscount());

        restaurant.addDiscount(25);
        assertEquals(25, restaurant.getDiscount());
    }

    // R6 – loyalty discount is applied every N orders
    @Test
    void testLoyaltyDiscountAppliedEveryNOrders() {
        restaurant.addDiscount(10);
        restaurant.addLoyaltyDiscount(5, 10); // 5% extra every 10 orders

        assertEquals(10, restaurant.getTotalDiscount(1));  // 1 % 10 != 0
        assertEquals(10, restaurant.getTotalDiscount(9));  // 9 % 10 != 0
        assertEquals(15, restaurant.getTotalDiscount(10)); // 10 % 10 == 0
        assertEquals(10, restaurant.getTotalDiscount(11)); // 11 % 10 != 0
        assertEquals(10, restaurant.getTotalDiscount(19)); // 19 % 10 != 0
        assertEquals(15, restaurant.getTotalDiscount(20)); // 20 % 10 == 0
    }

    // R6 – loyalty discount with no regular discount
    @Test
    void testLoyaltyDiscountWithoutRegularDiscount() {
        restaurant.addLoyaltyDiscount(10, 5); // 10% every 5 orders

        assertEquals(0, restaurant.getTotalDiscount(1));  // 1 % 5 != 0
        assertEquals(0, restaurant.getTotalDiscount(4));  // 4 % 5 != 0
        assertEquals(10, restaurant.getTotalDiscount(5)); // 5 % 5 == 0
        assertEquals(0, restaurant.getTotalDiscount(6));  // 6 % 5 != 0
    }

    // R6 – loyalty discount with zero amount is same as no loyalty discount
    @Test
    void testLoyaltyDiscountWithZeroAmount() {
        restaurant.addDiscount(15);
        restaurant.addLoyaltyDiscount(0, 10); // 0% every 10 orders

        assertEquals(15, restaurant.getTotalDiscount(0));
        assertEquals(15, restaurant.getTotalDiscount(10));
        assertEquals(15, restaurant.getTotalDiscount(20));
    }

    // R6 – updating loyalty discount overrides previous loyalty discount
    @Test
    void testUpdateLoyaltyDiscount() {
        restaurant.addDiscount(10);
        restaurant.addLoyaltyDiscount(5, 10);
        assertEquals(10, restaurant.getTotalDiscount(0));

        restaurant.addLoyaltyDiscount(8, 5); // Change to 8% every 5 orders
        assertEquals(18, restaurant.getTotalDiscount(5)); // 10 + 8
        assertEquals(10, restaurant.getTotalDiscount(1));  // only regular discount
    }

    // R6 – default loyalty discount has high threshold so it never triggers
    @Test
    void testDefaultLoyaltyDiscountNeverTriggers() {
        restaurant.addDiscount(10);
        // Default loyalty discount is (0, 10000)

        assertEquals(10, restaurant.getTotalDiscount(0));
        assertEquals(10, restaurant.getTotalDiscount(100));
        assertEquals(10, restaurant.getTotalDiscount(9999));
        // Only at 10000 would it trigger, but amount is 0 anyway
    }

    @Test
    void testRestaurantExposesItsOpeningSchedule() {
        assertNotNull(restaurant.getOpeningSchedule());
    }

    @Test
    void testRestaurantUsesConfiguredOpeningHours() {
        restaurant.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2)));

        assertTrue(restaurant.isOpenAt(LocalDateTime.of(2026, 10, 12, 13, 0)));
    }

    @Test
    void testRestaurantReturnsNextOpeningDateTime() {
        restaurant.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2)));

        assertEquals(LocalDateTime.of(2026, 10, 12, 12, 0), restaurant.getNextOpeningDateTime(LocalDateTime.of(2026, 10, 12, 10, 0)));
    }

    @Test
    void testRestaurantPreparationScheduleIsInitiallyEmpty() {
        assertTrue(restaurant.getPreparationSchedule().isEmpty());
    }

    @Test
    void testRestaurantStoresPreparationInCookSchedule() {
        restaurant.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 1)));
        Order order = new Order(restaurant);
        order.addDish(new Dish("Margherita", 12, "Tomato and mozzarella", 20), 1);
        OrderItem orderItem = order.getOrderItems().getFirst();
        TimeSlot timeSlot = new TimeSlot(LocalDateTime.of(2026, 10, 12, 12, 0), LocalDateTime.of(2026, 10, 12, 12, 20));

        restaurant.addPreparation(0, timeSlot, orderItem);

        assertEquals(orderItem, restaurant.getPreparationSchedule().getCookSchedule(0).get(timeSlot));
    }

    @Test
    void testOpeningPeriodsCanHaveDifferentNumbersOfCooks() {
        OpeningHours lunch = new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0), 2);
        OpeningHours dinner = new OpeningHours(LocalTime.of(19, 0), LocalTime.of(22, 0), 4);

        restaurant.setOpeningHours(DayOfWeek.MONDAY, List.of(lunch, dinner));

        assertEquals(2, restaurant.getOpeningSchedule().getOpeningHours(DayOfWeek.MONDAY).get(0).numberOfCooks());
        assertEquals(4, restaurant.getOpeningSchedule().getOpeningHours(DayOfWeek.MONDAY).get(1).numberOfCooks());
        assertEquals(4, restaurant.getPreparationSchedule().getNumberOfCooks());
    }

    @Test
    void testRestaurantStoresOrderInFixedSlotWithoutAssigningCook() {
        Order order = new Order(restaurant);
        order.addDish(new Dish("Margherita", 12, "Tomato and mozzarella", 20), 2);
        TimeSlot timeSlot = new TimeSlot(LocalDateTime.of(2026, 10, 12, 12, 0), LocalDateTime.of(2026, 10, 12, 12, 30));

        restaurant.addOrderToFixedSlot(timeSlot, order);

        assertEquals(2, restaurant.getPreparationSchedule().countDishesInFixedSlot(timeSlot));
        assertEquals(0, restaurant.getPreparationSchedule().getNumberOfCooks());
    }

    @Test
    void testRestaurantUsesConfiguredCapacityPolicy() {
        CapacityPolicy capacityPolicy = mock(CapacityPolicy.class);
        Order order = new Order(restaurant);
        LocalDateTime evaluationTime = LocalDateTime.of(2026, 10, 12, 12, 0);
        LocalDateTime preparationTime = LocalDateTime.of(2026, 10, 12, 12, 30);
        when(capacityPolicy.getPreparationTime(order, restaurant, evaluationTime)).thenReturn(preparationTime);
        restaurant.setCapacityPolicy(capacityPolicy);

        assertSame(capacityPolicy, restaurant.getCapacityPolicy());
        assertEquals(preparationTime, restaurant.getPreparationTime(order, evaluationTime));
        verify(capacityPolicy).getPreparationTime(order, restaurant, evaluationTime);
    }

    @Test
    void testRestaurantCapacityPolicyCanBeReplaced() {
        CapacityPolicy firstPolicy = mock(CapacityPolicy.class);
        CapacityPolicy secondPolicy = mock(CapacityPolicy.class);
        Order order = new Order(restaurant);
        LocalDateTime evaluationTime = LocalDateTime.of(2026, 10, 12, 12, 0);
        LocalDateTime preparationTime = LocalDateTime.of(2026, 10, 12, 13, 0);
        when(secondPolicy.getPreparationTime(order, restaurant, evaluationTime)).thenReturn(preparationTime);
        restaurant.setCapacityPolicy(firstPolicy);
        restaurant.setCapacityPolicy(secondPolicy);

        assertSame(secondPolicy, restaurant.getCapacityPolicy());
        assertEquals(preparationTime, restaurant.getPreparationTime(order, evaluationTime));
        verifyNoInteractions(firstPolicy);
        verify(secondPolicy).getPreparationTime(order, restaurant, evaluationTime);
    }

    @Test
    void testCalculatingPreparationTimeDoesNotModifyPreparationSchedule() {
        CapacityPolicy capacityPolicy = mock(CapacityPolicy.class);
        Order order = new Order(restaurant);
        LocalDateTime evaluationTime = LocalDateTime.of(2026, 10, 12, 12, 0);
        when(capacityPolicy.getPreparationTime(order, restaurant, evaluationTime)).thenReturn(LocalDateTime.of(2026, 10, 12, 12, 30));
        restaurant.setCapacityPolicy(capacityPolicy);

        restaurant.getPreparationTime(order, evaluationTime);

        assertTrue(restaurant.getPreparationSchedule().isEmpty());
    }

    @Test
    void testRestaurantDelegatesPreparationReservationToConfiguredPolicy() {
        CapacityPolicy capacityPolicy = mock(CapacityPolicy.class);
        Order order = new Order(restaurant);
        LocalDateTime evaluationTime = LocalDateTime.of(2026, 10, 12, 12, 0);
        LocalDateTime preparationTime = LocalDateTime.of(2026, 10, 12, 12, 30);
        when(capacityPolicy.reservePreparation(order, restaurant, evaluationTime)).thenReturn(preparationTime);
        restaurant.setCapacityPolicy(capacityPolicy);

        assertEquals(preparationTime, restaurant.reservePreparation(order, evaluationTime));
        verify(capacityPolicy).reservePreparation(order, restaurant, evaluationTime);
    }

    @Test
    void testRestaurantRejectsOrderFromAnotherRestaurant() {
        Restaurant anotherRestaurant = new Restaurant("FastPock", RestaurantType.FASTFOOD, new Location("Nice", "Avenue Valrose", 28));
        Order order = new Order(anotherRestaurant);
        restaurant.setCapacityPolicy(mock(CapacityPolicy.class));

        assertThrows(IllegalArgumentException.class, () -> restaurant.getPreparationTime(order, LocalDateTime.of(2026, 10, 12, 12, 0)));
        assertThrows(IllegalArgumentException.class, () -> restaurant.reservePreparation(order, LocalDateTime.of(2026, 10, 12, 12, 0)));
    }

    @Test
    void testNullCapacityPolicyIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> restaurant.setCapacityPolicy(null));
    }

    @Test
    void testPreparationTimeRequiresConfiguredCapacityPolicy() {
        Order order = new Order(restaurant);

        assertThrows(IllegalStateException.class, () -> restaurant.getPreparationTime(order, LocalDateTime.of(2026, 10, 12, 12, 0)));
    }

    @Test
    void testNullOrderPreparationTimeIsRejected() {
        restaurant.setCapacityPolicy(mock(CapacityPolicy.class));

        assertThrows(IllegalArgumentException.class, () -> restaurant.getPreparationTime(null, LocalDateTime.of(2026, 10, 12, 12, 0)));
    }

    @Test
    void testNullEvaluationTimeIsRejected() {
        restaurant.setCapacityPolicy(mock(CapacityPolicy.class));

        assertThrows(IllegalArgumentException.class, () -> restaurant.getPreparationTime(new Order(restaurant), null));
    }
}
