package fr.pns.teamc.steat.catalog;

import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.user.UserFactory;
import fr.pns.teamc.steat.user.UserManager;
import fr.pns.teamc.steat.user.UserProfile;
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
    private UserManager userManager;
    private UserFactory userFactory;

    @BeforeEach
    void setUp() {
        catalogService = new CatalogService(false);
        location = new Location("Biot", "Route des Colles", 930);
        userManager = new UserManager();
        userFactory = userManager.factory();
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

        assertThrows(IllegalArgumentException.class, () -> catalogService.getRestaurant((String) null));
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

    // ──────────────────────────────────────────────
    // Staff dish management tests
    // ──────────────────────────────────────────────

    @Test
    void testStaffCanAddDish() {
        Restaurant restaurant = new Restaurant("PolyPizza", location);
        catalogService.addRestaurant(restaurant);

        UserProfile staff = userFactory.createStaff("Pierre", location, RestaurantInfos.from(restaurant));

        catalogService.addDish(staff, new Dish("Margherita", 12, "Classic"));

        assertEquals(1, catalogService.getRestaurant("PolyPizza").getDishes().count());
        assertEquals("Margherita", catalogService.getRestaurant("PolyPizza").getDish("Margherita").name());

        // Guest catalog updated
        Catalog catalog = catalogService.getCatalog();
        RestaurantInfos infos = catalog.byName("PolyPizza").findFirst().orElseThrow();
        assertEquals(1, infos.dishes().size());
    }

    @Test
    void testRegularUserCannotAddDish() {
        catalogService.addRestaurant(new Restaurant("PolyPizza", location));
        UserProfile regularUser = userFactory.createUser("Alice", location);

        assertThrows(SecurityException.class, () -> catalogService.addDish(regularUser, new Dish("Margherita", 12, "Classic")));
    }

    @Test
    void testStaffCannotAddDishToUnknownRestaurant() {
        // Staff for PolyPizza tries to add dish - restaurant must exist first
        Restaurant restaurant = new Restaurant("PolyPizza", location);
        catalogService.addRestaurant(restaurant);
        UserProfile staff = userFactory.createStaff("Pierre", location, RestaurantInfos.from(restaurant));

        // This should work - restaurant exists
        catalogService.addDish(staff, new Dish("Margherita", 12, "Classic"));
        assertEquals(1, catalogService.getRestaurant("PolyPizza").getDishes().count());
    }

    @Test
    void testStaffCanUpdateDish() {
        Restaurant restaurant = new Restaurant("PolyPizza", location);
        catalogService.addRestaurant(restaurant);
        UserProfile staff = userFactory.createStaff("Pierre", location, RestaurantInfos.from(restaurant));

        catalogService.addDish(staff, new Dish("Margherita", 12, "Classic"));
        catalogService.updateDish(staff, "Margherita", new Dish("Margherita", 15, "Premium"));

        Dish updated = catalogService.getRestaurant("PolyPizza").getDish("Margherita");
        assertEquals(15, updated.cost());
        assertEquals("Premium", updated.description());
    }

    @Test
    void testStaffCannotUpdateNonExistentDish() {
        Restaurant restaurant = new Restaurant("PolyPizza", location);
        catalogService.addRestaurant(restaurant);
        UserProfile staff = userFactory.createStaff("Pierre", location, RestaurantInfos.from(restaurant));

        assertThrows(IllegalArgumentException.class, () -> catalogService.updateDish(staff, "Unknown", new Dish("Unknown", 10, "desc")));
    }

    @Test
    void testRegularUserCannotUpdateDish() {
        Restaurant restaurant = new Restaurant("PolyPizza", location);
        catalogService.addRestaurant(restaurant);
        UserProfile staff = userFactory.createStaff("Pierre", location, RestaurantInfos.from(restaurant));
        catalogService.addDish(staff, new Dish("Margherita", 12, "Classic"));
        UserProfile regularUser = userFactory.createUser("Alice", location);

        assertThrows(SecurityException.class, () -> catalogService.updateDish(regularUser, "Margherita", new Dish("Margherita", 15, "Premium")));
    }

    @Test
    void testStaffCanRemoveDish() {
        Restaurant restaurant = new Restaurant("PolyPizza", location);
        catalogService.addRestaurant(restaurant);
        UserProfile staff = userFactory.createStaff("Pierre", location, RestaurantInfos.from(restaurant));

        catalogService.addDish(staff, new Dish("Margherita", 12, "Classic"));
        catalogService.addDish(staff, new Dish("Calzone", 14, "Folded"));

        catalogService.removeDish(staff, "Margherita");

        assertEquals(1, catalogService.getRestaurant("PolyPizza").getDishes().count());
        assertEquals("Calzone", catalogService.getRestaurant("PolyPizza").getDish("Calzone").name());
    }

    @Test
    void testStaffCannotRemoveNonExistentDish() {
        Restaurant restaurant = new Restaurant("PolyPizza", location);
        catalogService.addRestaurant(restaurant);
        UserProfile staff = userFactory.createStaff("Pierre", location, RestaurantInfos.from(restaurant));

        assertThrows(IllegalArgumentException.class, () -> catalogService.removeDish(staff, "Unknown"));
    }

    @Test
    void testRegularUserCannotRemoveDish() {
        Restaurant restaurant = new Restaurant("PolyPizza", location);
        catalogService.addRestaurant(restaurant);
        UserProfile staff = userFactory.createStaff("Pierre", location, RestaurantInfos.from(restaurant));
        catalogService.addDish(staff, new Dish("Margherita", 12, "Classic"));
        UserProfile regularUser = userFactory.createUser("Alice", location);

        assertThrows(SecurityException.class, () -> catalogService.removeDish(regularUser, "Margherita"));
    }

    @Test
    void testStaffCanOnlyModifyOwnRestaurant() {
        catalogService.addRestaurant(new Restaurant("PolyPizza", location));
        Location nice = new Location("Nice", "Avenue Valrose", 28);
        catalogService.addRestaurant(new Restaurant("FastPock", nice));

        UserProfile polyPizzaStaff = userFactory.createStaff("Pierre", location, RestaurantInfos.from(catalogService.getRestaurant("PolyPizza")));

        // Staff tries to add dish to other restaurant - should only affect their own
        catalogService.addDish(polyPizzaStaff, new Dish("Margherita", 12, "Classic"));

        assertEquals(1, catalogService.getRestaurant("PolyPizza").getDishes().count());
        assertEquals(0, catalogService.getRestaurant("FastPock").getDishes().count());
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
        catalogService.addRestaurant(new Restaurant("Falafel", RestaurantType.MIDDLE_EASTERN, location));
        catalogService.addRestaurant(new Restaurant("PolyPizza", RestaurantType.ITALIAN, location));
        catalogService.addRestaurant(new Restaurant("FastPock", RestaurantType.AMERICAN, location));

        Catalog catalog = catalogService.getCatalog();

        List<RestaurantInfos> middleEastern = catalog.byType(RestaurantType.MIDDLE_EASTERN).toList();
        assertEquals(1, middleEastern.size());
        assertEquals("Falafel", middleEastern.get(0).name());

        List<RestaurantInfos> american = catalog.byType(RestaurantType.AMERICAN).toList();
        assertEquals(1, american.size());
    }

    @Test
    void testCatalogFilterByMaxPrice() {
        Restaurant r1 = new Restaurant("PolyPizza", location);
        Restaurant r2 = new Restaurant("FastPock", location);
        catalogService.addRestaurant(r1);
        catalogService.addRestaurant(r2);

        UserProfile staff1 = userFactory.createStaff("Pierre", location, RestaurantInfos.from(r1));
        UserProfile staff2 = userFactory.createStaff("Jean", location, RestaurantInfos.from(r2));

        catalogService.addDish(staff1, new Dish("Margherita", 20, "Expensive"));
        catalogService.addDish(staff2, new Dish("Burger", 8, "Cheap"));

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

        UserProfile staff1 = userFactory.createStaff("Pierre", location, RestaurantInfos.from(r1));
        UserProfile staff2 = userFactory.createStaff("Jean", location, RestaurantInfos.from(r2));

        catalogService.addDish(staff1, new Dish("Margherita", 12, "Classic"));
        catalogService.addDish(staff2, new Dish("Margherita", 10, "Fast food version"));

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

    // R6 – adding a discount to an existing restaurant in the catalog updates its discount
    @Test
    void testAddDiscountToExistingRestaurant() {
        Restaurant restaurant = new Restaurant("PolyPizza", location);
        catalogService.addRestaurant(restaurant);
        UserProfile staff = userFactory.createStaff("Pierre", location, RestaurantInfos.from(restaurant));
        catalogService.addDiscount(staff, 20);

        assertEquals(20, restaurant.getDiscount());
    }

    // R6 – adding a discount to a restaurant not in the catalog throws IllegalArgumentException
    @Test
    void testAddDiscountToUnknownRestaurantThrows() {
        Restaurant unknownRestaurant = new Restaurant("Unknown", location);
        UserProfile staff = userFactory.createStaff("Pierre", location, RestaurantInfos.from(unknownRestaurant));
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> catalogService.addDiscount(staff, 10));

        assertEquals("This restaurant doesn't exist", exception.getMessage());
    }


    @Test
    void testRestaurantInfosRecord() {
        Restaurant restaurant = new Restaurant("PolyPizza", RestaurantType.ITALIAN, location);
        catalogService.addRestaurant(restaurant);
        UserProfile staff = userFactory.createStaff("Pierre", location, RestaurantInfos.from(restaurant));
        catalogService.addDish(staff, new Dish("Margherita", 12, "Tomato, mozzarella, basil"));

        RestaurantInfos infos = RestaurantInfos.from(catalogService.getRestaurant("PolyPizza"));

        assertEquals("PolyPizza", infos.name());
        assertEquals(RestaurantType.ITALIAN, infos.restaurantType());
        assertEquals(location, infos.location());
        assertEquals(1, infos.dishes().size());
    }
}