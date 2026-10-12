package fr.pns.teamc.steat.catalog;

import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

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
        restaurant.addDish(new Dish("Margherita", 12, "Tomato, mozzarella, basil", 10));

        assertThrows(IllegalArgumentException.class, () -> restaurant.addDish(new Dish("Margherita", 9, "Another margherita", 10)));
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

    @Test
    void testRestaurantUsesConfiguredOpeningHours() {
        restaurant.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0))));

        assertTrue(restaurant.isOpenAt(LocalDateTime.of(2026, 10, 12, 13, 0)));
    }

    @Test
    void testRestaurantReturnsNextOpeningDateTime() {
        restaurant.setOpeningHours(DayOfWeek.MONDAY, List.of(new OpeningHours(LocalTime.of(12, 0), LocalTime.of(14, 0))));

        assertEquals(LocalDateTime.of(2026, 10, 12, 12, 0), restaurant.getNextOpeningDateTime(LocalDateTime.of(2026, 10, 12, 10, 0)));
    }
}
