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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SuggestionValidatorTest {

    private Restaurant polyPizza;
    private Dish margherita;
    private Dish tiramisu;
    private Dish pannaCotta;
    private Dish cola;
    private Dish salad;
    private Dish burger;
    private Order order;
    private SuggestionValidator validator;

    @BeforeEach
    void setUp() {
        margherita = new Dish("Margherita", 12, "Tomato, mozzarella, basil", DishCategory.MAIN);
        tiramisu = new Dish("Tiramisu", 6, "Coffee and mascarpone", DishCategory.DESSERT);
        pannaCotta = new Dish("Panna cotta", 5, "Cream and caramel", DishCategory.DESSERT);
        cola = new Dish("Cola", 3, "Soft drink", DishCategory.DRINK);
        salad = new Dish("Caesar salad", 8, "Chicken and parmesan", DishCategory.STARTER);
        burger = new Dish("Burger", 10, "Beef burger", DishCategory.MAIN);

        polyPizza = new Restaurant("PolyPizza", new Location("Biot", "Route des Colles", 930));
        polyPizza.addDish(margherita);
        polyPizza.addDish(tiramisu);
        polyPizza.addDish(pannaCotta);
        polyPizza.addDish(cola);
        polyPizza.addDish(salad);
        Restaurant polyBurger = new Restaurant("PolyBurger", new Location("Nice", "Avenue Valrose", 28));
        polyBurger.addDish(burger);

        CatalogService catalogService = new CatalogService();
        catalogService.addRestaurant(polyPizza);
        catalogService.addRestaurant(polyBurger);

        UserProfile user = new UserManager().factory().createUser("test", new Location("Nice", "foo", 1));
        order = new OrderController(null).createOrder(user, polyPizza);
        order.addDish(margherita, 1);
        validator = new SuggestionValidator(catalogService);
    }

    // AI3 – valid suggestions are kept, in the same order
    @Test
    void testValidSuggestionsAreKept() {
        List<Dish> result = validator.validate(order, List.of(tiramisu, cola));

        assertEquals(List.of(tiramisu, cola), result);
    }

    // AI3 – a dish of another restaurant is discarded
    @Test
    void testDishFromAnotherRestaurantIsDiscarded() {
        List<Dish> result = validator.validate(order, List.of(burger, cola));

        assertEquals(List.of(cola), result);
    }

    // AI3 – a dish that is in no menu at all is discarded
    @Test
    void testUnknownDishIsDiscarded() {
        Dish unknown = new Dish("Unknown", 1, "Not on any menu", DishCategory.DRINK);

        List<Dish> result = validator.validate(order, List.of(unknown, cola));

        assertEquals(List.of(cola), result);
    }

    // AI3 – two dishes of the same category are never both kept
    @Test
    void testOnlyOneDishPerCategory() {
        List<Dish> result = validator.validate(order, List.of(tiramisu, pannaCotta, cola));

        assertEquals(List.of(tiramisu, cola), result);
    }

    // AI3 – at most 2 dishes are kept
    @Test
    void testAtMostTwoDishes() {
        List<Dish> result = validator.validate(order, List.of(tiramisu, cola, salad));

        assertEquals(List.of(tiramisu, cola), result);
    }

    // AI3 – a discarded dish does not use up one of the 2 places
    @Test
    void testDiscardedDishesDoNotCountInTheLimit() {
        List<Dish> result = validator.validate(order, List.of(burger, tiramisu, cola, salad));

        assertEquals(List.of(tiramisu, cola), result);
    }

    // AI3 – the same dish suggested twice is kept once
    @Test
    void testDuplicateSuggestionIsKeptOnce() {
        List<Dish> result = validator.validate(order, List.of(cola, cola));

        assertEquals(List.of(cola), result);
    }

    // AI3 – a null dish in the raw suggestions is ignored
    @Test
    void testNullDishIsIgnored() {
        List<Dish> result = validator.validate(order, Arrays.asList(null, cola));

        assertEquals(List.of(cola), result);
    }

    // AI3 – no raw suggestion gives no validated suggestion
    @Test
    void testNoRawSuggestion() {
        assertTrue(validator.validate(order, List.of()).isEmpty());
        assertTrue(validator.validate(order, null).isEmpty());
    }

    // AI3 – an empty order has no restaurant, so nothing can be validated
    @Test
    void testEmptyOrderGivesNoSuggestion() {
        UserProfile user = new UserManager().factory().createUser("test", new Location("Nice", "foo", 1));
        Restaurant restaurant = new Restaurant("Test", new Location("Nice", "foo", 1));
        Order emptyOrder = new OrderController(null).createOrder(user, restaurant);

        assertTrue(validator.validate(emptyOrder, List.of(cola)).isEmpty());
    }

    // AI3 – the validator does not modify the list it receives
    @Test
    void testRawSuggestionsAreNotModified() {
        List<Dish> raw = new ArrayList<>(List.of(tiramisu, pannaCotta, burger));

        validator.validate(order, raw);

        assertEquals(List.of(tiramisu, pannaCotta, burger), raw);
    }
}
