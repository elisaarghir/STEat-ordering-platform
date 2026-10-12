package fr.pns.teamc.steat.recommendation;

import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.DishCategory;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.order.OrderController.Order;
import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AIRecommendationStrategyTest {

    private Restaurant polyPizza;
    private Dish tiramisu;
    private Dish pannaCotta;
    private Dish cola;
    private Dish burger;
    private Order order;
    private ExternalAIServiceClient aiServiceClient;
    private AIRecommendationStrategy strategy;

    @BeforeEach
    void setUp() {
        Dish margherita = new Dish("Margherita", 12, "Tomato, mozzarella, basil", DishCategory.MAIN);
        tiramisu = new Dish("Tiramisu", 6, "Coffee and mascarpone", DishCategory.DESSERT);
        pannaCotta = new Dish("Panna cotta", 5, "Cream and caramel", DishCategory.DESSERT);
        cola = new Dish("Cola", 3, "Soft drink", DishCategory.DRINK);
        burger = new Dish("Burger", 10, "Beef burger", DishCategory.MAIN);

        polyPizza = new Restaurant("PolyPizza", new Location("Biot", "Route des Colles", 930));
        polyPizza.addDish(margherita);
        polyPizza.addDish(tiramisu);
        polyPizza.addDish(pannaCotta);
        polyPizza.addDish(cola);
        Restaurant polyBurger = new Restaurant("PolyBurger", new Location("Nice", "Avenue Valrose", 28));
        polyBurger.addDish(burger);

        CatalogService catalogService = new CatalogService();
        catalogService.addRestaurant(polyPizza);
        catalogService.addRestaurant(polyBurger);

        order = new OrderController(null).createOrder();
        order.addDish(margherita, 1);

        aiServiceClient = mock(ExternalAIServiceClient.class);
        strategy = new AIRecommendationStrategy(aiServiceClient, new SuggestionValidator(catalogService));
    }

    // AI3 – valid suggestions of the AI service are returned
    @Test
    void testValidSuggestionsAreReturned() {
        when(aiServiceClient.getSuggestions(order)).thenReturn(List.of(tiramisu, cola));

        assertEquals(List.of(tiramisu, cola), strategy.suggest(order));
        verify(aiServiceClient).getSuggestions(order);
    }

    // AI3 – a suggestion rejected by the validator (unavailable dish) is not returned
    @Test
    void testUnavailableSuggestionIsRejected() {
        polyPizza.setDishAvailable(tiramisu, false);
        when(aiServiceClient.getSuggestions(order)).thenReturn(List.of(tiramisu, cola));

        assertEquals(List.of(cola), strategy.suggest(order));
    }

    // AI3 – a suggestion of another restaurant is rejected
    @Test
    void testSuggestionOfAnotherRestaurantIsRejected() {
        when(aiServiceClient.getSuggestions(order)).thenReturn(List.of(burger, cola));

        assertEquals(List.of(cola), strategy.suggest(order));
    }

    // AI3 – two suggestions of the same category: only one is returned
    @Test
    void testTwoDessertsAreNotBothReturned() {
        when(aiServiceClient.getSuggestions(order)).thenReturn(List.of(tiramisu, pannaCotta));

        assertEquals(List.of(tiramisu), strategy.suggest(order));
    }

    // AI3 – when no AI suggestion is valid, the result is empty
    @Test
    void testNoValidSuggestionGivesEmptyList() {
        when(aiServiceClient.getSuggestions(order)).thenReturn(List.of(burger));

        assertTrue(strategy.suggest(order).isEmpty());
    }

    // AI3 – the validator is called with the order and the raw suggestions of the AI service
    @Test
    void testValidatorReceivesTheRawSuggestions() {
        SuggestionValidator validator = mock(SuggestionValidator.class);
        List<Dish> raw = List.of(tiramisu, burger);
        when(aiServiceClient.getSuggestions(order)).thenReturn(raw);
        when(validator.validate(order, raw)).thenReturn(List.of(tiramisu));

        List<Dish> result = new AIRecommendationStrategy(aiServiceClient, validator).suggest(order);

        assertEquals(List.of(tiramisu), result);
        verify(validator).validate(order, raw);
    }

    // AI3 – a failure of the AI service is propagated (the resilient strategy handles it)
    @Test
    void testFailureOfTheAIServiceIsPropagated() {
        when(aiServiceClient.getSuggestions(order)).thenThrow(new IllegalStateException("AI service down"));

        assertThrows(IllegalStateException.class, () -> strategy.suggest(order));
    }
}