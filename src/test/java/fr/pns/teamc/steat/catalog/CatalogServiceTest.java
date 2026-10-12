package fr.pns.teamc.steat.catalog;

import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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


    @Test
    void testCatalogFilterByCity() {
        Location nice = new Location("Nice", "Avenue Valrose", 28);
        Location biot = new Location("Biot", "Route des Colles", 930);

        catalogService.addRestaurant(new Restaurant("PolyPizza", biot));
        catalogService.addRestaurant(new Restaurant("FastPock", nice));
        catalogService.addRestaurant(new Restaurant("LeBistro", nice));

        Catalog catalog = catalogService.getCatalog();

        List<RestaurantInfos> niceRestaurants = catalog.byCity("Nice").toList();
        assertEquals(2, niceRestaurants.size());
        assertTrue(niceRestaurants.stream().allMatch(r -> r.location().city().equalsIgnoreCase("Nice")));

        List<RestaurantInfos> biotRestaurants = catalog.byCity("Biot").toList();
        assertEquals(1, biotRestaurants.size());
    }

    @Test
    void testCatalogFilterByType() {
        catalogService.addRestaurant(new Restaurant("CrousU", RestaurantType.CROUS, location));
        catalogService.addRestaurant(new Restaurant("PolyPizza", RestaurantType.RESTAURANT, location));
        catalogService.addRestaurant(new Restaurant("FastPock", RestaurantType.FASTFOOD, location));

        Catalog catalog = catalogService.getCatalog();

        List<RestaurantInfos> crous = catalog.byType(RestaurantType.CROUS).toList();
        assertEquals(1, crous.size());
        assertEquals("CrousU", crous.get(0).name());

        List<RestaurantInfos> fastfood = catalog.byType(RestaurantType.FASTFOOD).toList();
        assertEquals(1, fastfood.size());
    }

    @Test
    void testCatalogFilterByMaxPrice() {
        Restaurant r1 = new Restaurant("PolyPizza", location);
        Restaurant r2 = new Restaurant("FastPock", location);
        catalogService.addRestaurant(r1);
        catalogService.addRestaurant(r2);

        catalogService.addDish("PolyPizza", new Dish("Margherita", 20, "Expensive"));
        catalogService.addDish("FastPock", new Dish("Burger", 8, "Cheap"));

        Catalog catalog = catalogService.getCatalog();

        List<RestaurantInfos> cheap = catalog.withMaxPrice(10).toList();
        assertEquals(1, cheap.size());
        assertEquals("FastPock", cheap.get(0).name());

        List<RestaurantInfos> affordable = catalog.withMaxPrice(20).toList();
        assertEquals(2, affordable.size());
    }

    @Test
    void testCatalogFilterByDishName() {
        Restaurant r1 = new Restaurant("PolyPizza", location);
        Restaurant r2 = new Restaurant("FastPock", location);
        catalogService.addRestaurant(r1);
        catalogService.addRestaurant(r2);

        catalogService.addDish("PolyPizza", new Dish("Margherita", 12, "Classic"));
        catalogService.addDish("FastPock", new Dish("Margherita", 10, "Fast food version"));

        Catalog catalog = catalogService.getCatalog();

        List<RestaurantInfos> margheritaPlaces = catalog.withDishName("Margherita").toList();
        assertEquals(2, margheritaPlaces.size());
    }

    @Test
    void testCatalogReturnsImmutableSnapshot() {
        catalogService.addRestaurant(new Restaurant("PolyPizza", location));
        Catalog catalog = catalogService.getCatalog();

        // Get the list of restaurants from catalog
        List<RestaurantInfos> restaurants = catalog.all().toList();
        
        // Add another restaurant to the service
        catalogService.addRestaurant(new Restaurant("FastPock", location));
        
        // The catalog snapshot should not have changed
        assertEquals(1, restaurants.size());
        assertEquals("PolyPizza", restaurants.get(0).name());
        
        // But the service's catalog should now have 2
        assertEquals(2, catalogService.getCatalog().all().count());
    }

    @Test
    void testRestaurantInfosRecord() {
        Restaurant restaurant = new Restaurant("PolyPizza", RestaurantType.FASTFOOD, location);
        catalogService.addRestaurant(restaurant);
        catalogService.addDish("PolyPizza", new Dish("Margherita", 12, "Tomato, mozzarella, basil"));

        RestaurantInfos infos = RestaurantInfos.from(catalogService.getRestaurant("PolyPizza"));

        assertEquals("PolyPizza", infos.name());
        assertEquals(RestaurantType.FASTFOOD, infos.restaurantType());
        assertEquals(location, infos.location());
        assertEquals(1, infos.dishes().size());
    }
}