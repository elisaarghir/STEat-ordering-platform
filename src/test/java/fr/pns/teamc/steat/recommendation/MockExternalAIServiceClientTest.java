package fr.pns.teamc.steat.recommendation;

import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.DishCategory;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.order.OrderController.Order;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.user.UserManager;
import fr.pns.teamc.steat.user.UserProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MockExternalAIServiceClientTest {

    private CatalogService catalogService;
    private Dish margherita;
    private Dish calzone;
    private Dish tiramisu;
    private Dish cola;
    private Dish burger;
    private Order order;

    @BeforeEach
    void setUp() {
        margherita = new Dish("Margherita", 12, "Tomato, mozzarella, basil", DishCategory.MAIN);
        calzone = new Dish("Calzone", 14, "Folded pizza with ham and cheese", DishCategory.MAIN);
        tiramisu = new Dish("Tiramisu", 6, "Coffee and mascarpone", DishCategory.DESSERT);
        cola = new Dish("Cola", 3, "Soft drink", DishCategory.DRINK);
        burger = new Dish("Burger", 10, "Beef burger", DishCategory.MAIN);

        Restaurant polyPizza = new Restaurant("PolyPizza", new Location("Biot", "Route des Colles", 930));
        polyPizza.addDish(margherita);
        polyPizza.addDish(calzone);
        polyPizza.addDish(tiramisu);
        polyPizza.addDish(cola);
        Restaurant polyBurger = new Restaurant("PolyBurger", new Location("Nice", "Avenue Valrose", 28));
        polyBurger.addDish(burger);

        catalogService = new CatalogService();
        catalogService.addRestaurant(polyPizza);
        catalogService.addRestaurant(polyBurger);

        UserProfile user = new UserManager().factory().createUser("test", new Location("Nice", "foo", 1));
        order = new OrderController(null).createOrder(user, polyPizza);
        order.addDish(margherita, 1);
    }

    // AI3 – the mock never returns more than 3 raw suggestions
    @Test
    void testReturnsAtMostThreeSuggestions() {
        ExternalAIServiceClient client = new MockExternalAIServiceClient(catalogService, new Random(1));

        assertEquals(3, client.getSuggestions(order).size());
    }

    // AI3 – the mock never suggests a dish already in the order
    @Test
    void testDoesNotSuggestDishesAlreadyInTheOrder() {
        ExternalAIServiceClient client = new MockExternalAIServiceClient(catalogService, new Random(1));

        for (int i = 0; i < 50; i++) {
            assertFalse(client.getSuggestions(order).contains(margherita));
        }
    }

    // AI3 – suggestions come from the catalog, even from other restaurants (raw suggestions)
    @Test
    void testSuggestionsComeFromTheWholeCatalog() {
        ExternalAIServiceClient client = new MockExternalAIServiceClient(catalogService, new Random(1));
        List<Dish> catalogDishes = List.of(margherita, calzone, tiramisu, cola, burger);

        boolean fromOtherRestaurant = false;
        for (int i = 0; i < 50; i++) {
            List<Dish> suggestions = client.getSuggestions(order);
            assertTrue(catalogDishes.containsAll(suggestions));
            fromOtherRestaurant |= suggestions.contains(burger);
        }
        assertTrue(fromOtherRestaurant);
    }

    // AI3 – the same seed gives the same suggestions
    @Test
    void testSameSeedGivesSameSuggestions() {
        ExternalAIServiceClient first = new MockExternalAIServiceClient(catalogService, new Random(42));
        ExternalAIServiceClient second = new MockExternalAIServiceClient(catalogService, new Random(42));

        assertEquals(first.getSuggestions(order), second.getSuggestions(order));
    }

    // AI3 – with an empty catalog, there is nothing to suggest
    @Test
    void testEmptyCatalogGivesNoSuggestion() {
        ExternalAIServiceClient client = new MockExternalAIServiceClient(new CatalogService(), new Random(1));

        assertTrue(client.getSuggestions(order).isEmpty());
    }

    // AI3 – the default constructor is usable
    @Test
    void testDefaultConstructor() {
        ExternalAIServiceClient client = new MockExternalAIServiceClient(catalogService);

        assertTrue(client.getSuggestions(order).size() <= 3);
    }
}
