 package fr.pns.teamc.steat.catalog;

import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    // AI3 – a dish added to the menu is available by default
    @Test
    void testAddedDishIsAvailableByDefault() {
        Dish dish = new Dish("Margherita", 12, "Tomato, mozzarella, basil");
        restaurant.addDish(dish);

        assertTrue(restaurant.isDishAvailable(dish));
    }

    // AI3 – a dish marked unavailable is no longer available
    @Test
    void testDishCanBeMarkedUnavailable() {
        Dish dish = new Dish("Margherita", 12, "Tomato, mozzarella, basil");
        restaurant.addDish(dish);

        restaurant.setDishAvailable(dish, false);

        assertFalse(restaurant.isDishAvailable(dish));
    }

    // AI3 – an unavailable dish can be made available again
    @Test
    void testDishCanBeMadeAvailableAgain() {
        Dish dish = new Dish("Margherita", 12, "Tomato, mozzarella, basil");
        restaurant.addDish(dish);
        restaurant.setDishAvailable(dish, false);

        restaurant.setDishAvailable(dish, true);

        assertTrue(restaurant.isDishAvailable(dish));
    }

    // AI3 – a dish that is not on the menu is not available
    @Test
    void testDishNotOnTheMenuIsNotAvailable() {
        Dish dish = new Dish("Margherita", 12, "Tomato, mozzarella, basil");

        assertFalse(restaurant.isDishAvailable(dish));
    }

    // AI3 – the availability of an unknown dish cannot be changed
    @Test
    void testSetAvailabilityOfUnknownDishIsRejected() {
        Dish dish = new Dish("Margherita", 12, "Tomato, mozzarella, basil");

        assertThrows(IllegalArgumentException.class, () -> restaurant.setDishAvailable(dish, false));
    }

    // AI3 – getAvailableDishes only returns the dishes that are available
    @Test
    void testGetAvailableDishesExcludesUnavailableDishes() {
        Dish margherita = new Dish("Margherita", 12, "Tomato, mozzarella, basil");
        Dish calzone = new Dish("Calzone", 14, "Folded pizza with ham and cheese");
        restaurant.addDish(margherita);
        restaurant.addDish(calzone);
        restaurant.setDishAvailable(calzone, false);

        assertEquals(java.util.List.of(margherita), restaurant.getAvailableDishes().toList());
    }
}

