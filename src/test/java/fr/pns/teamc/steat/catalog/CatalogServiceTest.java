package fr.pns.teamc.steat.catalog;

import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CatalogServiceTest {

    private CatalogService catalogService;
    private Location location;

    @BeforeEach
    void setUp() {
        catalogService = new CatalogService();
        location = new Location("Biot", "Route des Colles", 930);
    }

    // C5 – the user can only select a pre-recorded restaurant
    @Test
    void testGetUnknownRestaurantThrows() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> catalogService.getRestaurant("Unknown"));

        assertEquals("Unknown restaurant: Unknown", exception.getMessage());
    }

    // C5 – the user can only select a pre-recorded restaurant
    @Test
    void testGetRestaurantWithNullNameThrows() {
        catalogService.addRestaurant(new Restaurant("PolyPizza", location));

        assertThrows(IllegalArgumentException.class, () -> catalogService.getRestaurant(null));
    }

    // R3 – dishes can only be registered in an existing restaurant
    @Test
    void testAddDishToUnknownRestaurantThrows() {
        Dish dish = new Dish("Margherita", 12, "Tomato, mozzarella, basil");

        assertThrows(IllegalArgumentException.class, () -> catalogService.addDish("Unknown", dish));
    }

    // C5 – only real restaurants can be selected from the catalog
    @Disabled("Bug #40: CatalogService.addRestaurant accepts null")
    @Test
    void testAddingNullRestaurantIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> catalogService.addRestaurant(null));
    }

    // C5 – a restaurant is selected by name, so names must be unique
    @Disabled("Bug #40: CatalogService accepts two restaurants with the same name")
    @Test
    void testAddingRestaurantWithExistingNameIsRejected() {
        catalogService.addRestaurant(new Restaurant("PolyPizza", location));

        assertThrows(IllegalArgumentException.class, () -> catalogService.addRestaurant(new Restaurant("PolyPizza", location)));
    }

    // R3 – only real dishes can be registered
    @Disabled("Bug #39: CatalogService.addDish accepts a null dish")
    @Test
    void testAddingNullDishThroughCatalogIsRejected() {
        catalogService.addRestaurant(new Restaurant("PolyPizza", location));

        assertThrows(IllegalArgumentException.class, () -> catalogService.addDish("PolyPizza", null));
    }

    // R6 – adding a discount to an existing restaurant in the catalog updates its discount
    @Test
    void testAddDiscountToExistingRestaurant() {
        Restaurant restaurant = new Restaurant("PolyPizza", location);
        catalogService.addRestaurant(restaurant);

        catalogService.addDiscount(restaurant, 20);

        assertEquals(20, restaurant.getDiscount());
    }

    // R6 – adding a discount to a restaurant not in the catalog throws IllegalArgumentException
    @Test
    void testAddDiscountToUnknownRestaurantThrows() {
        Restaurant unknownRestaurant = new Restaurant("Unknown", location);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> catalogService.addDiscount(unknownRestaurant, 10));

        assertEquals("This restaurant doesn't exist", exception.getMessage());
    }
}

