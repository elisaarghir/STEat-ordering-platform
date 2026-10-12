package fr.pns.teamc.steat.recommendation;

import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.DishCategory;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.order.OrderController.Order;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.user.UserManager;
import fr.pns.teamc.steat.user.UserProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalFallbackStrategyTest {

    private OrderController orderController;
    private UserManager userManager;
    private UserProfile alice;
    private UserProfile bob;
    private Restaurant polyPizza;
    private Dish margherita;
    private Dish calzone;
    private Dish tiramisu;
    private Dish cola;
    private Dish burger;
    private LocalFallbackStrategy strategy;

    @BeforeEach
    void setUp() {
        orderController = new OrderController(null);
        userManager = new UserManager();
        alice = userManager.factory().createUser("TestAlice", new Location("Biot", "Route des Colles", 930));
        bob = userManager.factory().createUser("TestBob", new Location("Nice", "Avenue Valrose", 28));

        margherita = new Dish("Margherita", 12, "Tomato, mozzarella, basil", DishCategory.MAIN);
        calzone = new Dish("Calzone", 14, "Folded pizza with ham and cheese", DishCategory.MAIN);
        tiramisu = new Dish("Tiramisu", 6, "Coffee and mascarpone", DishCategory.DESSERT);
        cola = new Dish("Cola", 3, "Soft drink", DishCategory.DRINK);
        burger = new Dish("Burger", 10, "Beef burger", DishCategory.MAIN);

        polyPizza = new Restaurant("PolyPizza", new Location("Biot", "Route des Colles", 930));
        polyPizza.addDish(margherita);
        polyPizza.addDish(calzone);
        polyPizza.addDish(tiramisu);
        polyPizza.addDish(cola);
        Restaurant polyBurger = new Restaurant("PolyBurger", new Location("Nice", "Avenue Valrose", 28));
        polyBurger.addDish(burger);

        CatalogService catalogService = new CatalogService();
        catalogService.addRestaurant(polyPizza);
        catalogService.addRestaurant(polyBurger);

        strategy = new LocalFallbackStrategy(orderController.getOrderSaver(), userManager,
                new SuggestionValidator(catalogService));
    }

    private Order orderOf(Dish... dishes) {
        Order order = orderController.createOrder();
        for (Dish dish : dishes) {
            order.addDish(dish, 1);
        }
        return order;
    }

    private void saveOrder(UserProfile user, Dish... dishes) {
        DeliveryInfos infos = new DeliveryInfos(LocalTime.of(12, 0), user.location());
        orderController.getOrderSaver().saveOrder(orderOf(dishes), infos, user);
    }

    // AI3 – the dish most often ordered with a dish of the order is suggested
    @Test
    void testSuggestsTheMostFrequentlyCoOrderedDish() {
        saveOrder(alice, margherita, cola);
        saveOrder(alice, margherita, cola);
        saveOrder(alice, margherita, tiramisu);

        assertEquals(List.of(cola), strategy.suggest(orderOf(margherita)));
    }

    // AI3 – the past orders of all the users are used, not only those of one user
    @Test
    void testUsesThePastOrdersOfAllUsers() {
        saveOrder(alice, margherita, tiramisu);
        saveOrder(bob, margherita, cola);
        saveOrder(bob, margherita, cola);

        assertEquals(List.of(cola), strategy.suggest(orderOf(margherita)));
    }

    // AI3 – only one dish is suggested
    @Test
    void testSuggestsAtMostOneDish() {
        saveOrder(alice, margherita, cola, tiramisu);

        assertEquals(1, strategy.suggest(orderOf(margherita)).size());
    }

    // AI3 – a dish already in the order is not suggested
    @Test
    void testDoesNotSuggestADishAlreadyInTheOrder() {
        saveOrder(alice, margherita, cola);

        assertEquals(List.of(cola), strategy.suggest(orderOf(margherita, tiramisu)));
    }

    // AI3 – past orders without any dish of the current order are ignored
    @Test
    void testIgnoresPastOrdersWithoutAnyDishOfTheOrder() {
        saveOrder(alice, calzone, tiramisu);
        saveOrder(alice, calzone, tiramisu);
        saveOrder(alice, margherita, cola);

        assertEquals(List.of(cola), strategy.suggest(orderOf(margherita)));
    }

    // AI3 – a dish of another restaurant is never suggested
    @Test
    void testDoesNotSuggestADishOfAnotherRestaurant() {
        saveOrder(alice, margherita, burger);
        saveOrder(alice, margherita, burger);
        saveOrder(alice, margherita, cola);

        assertEquals(List.of(cola), strategy.suggest(orderOf(margherita)));
    }

    // AI3 – an unavailable dish is skipped: the next most frequent dish is suggested
    @Test
    void testSkipsAnUnavailableDish() {
        saveOrder(alice, margherita, cola);
        saveOrder(alice, margherita, cola);
        saveOrder(alice, margherita, tiramisu);
        polyPizza.setDishAvailable(cola, false);

        assertEquals(List.of(tiramisu), strategy.suggest(orderOf(margherita)));
    }

    // AI3 – on a tie, the dish with the smallest name is suggested
    @Test
    void testTieIsBrokenByName() {
        saveOrder(alice, margherita, tiramisu);
        saveOrder(alice, margherita, cola);

        assertEquals(List.of(cola), strategy.suggest(orderOf(margherita)));
    }

    // AI3 – with no past order, nothing is suggested
    @Test
    void testNoPastOrderGivesNoSuggestion() {
        assertTrue(strategy.suggest(orderOf(margherita)).isEmpty());
    }

    // AI3 – with an empty order, nothing is suggested
    @Test
    void testEmptyOrderGivesNoSuggestion() {
        saveOrder(alice, margherita, cola);

        assertTrue(strategy.suggest(orderController.createOrder()).isEmpty());
    }
}