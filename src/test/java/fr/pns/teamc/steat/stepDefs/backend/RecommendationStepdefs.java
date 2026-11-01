package fr.pns.teamc.steat.stepDefs.backend;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.DishCategory;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.payment.ExternalPaymentService;
import fr.pns.teamc.steat.payment.PaymentService;
import fr.pns.teamc.steat.recommendation.AIRecommendationStrategy;
import fr.pns.teamc.steat.recommendation.ExternalAIServiceClient;
import fr.pns.teamc.steat.recommendation.LocalFallbackStrategy;
import fr.pns.teamc.steat.recommendation.RecommendationStrategy;
import fr.pns.teamc.steat.recommendation.ResilientRecommendationStrategy;
import fr.pns.teamc.steat.recommendation.SuggestionValidator;
import fr.pns.teamc.steat.user.UserManager;
import fr.pns.teamc.steat.user.UserProfile;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class RecommendationStepdefs {

    private static final DeliveryInfos ANY_DELIVERY =
            new DeliveryInfos(LocalTime.NOON, new Location("Biot", "Route des Colles", 930), "D-past");

    private final CatalogService catalog = new CatalogService(false);
    private final UserManager userManager = new UserManager();
    private final OrderController orderController;
    private final RecommendationStrategy strategy;

    // behaviour of the mocked AI service, changed by the "Given the AI service ..." steps
    private Function<Order, List<Dish>> aiBehaviour = order -> List.of();

    private UserProfile customer;
    private Order order;
    private List<Dish> suggestions;

    public RecommendationStepdefs() {
        App app = mock(App.class);
        when(app.getDeliveryService()).thenReturn(new ExternalDeliveryService());
        PaymentService acceptingPayment = mock(ExternalPaymentService.class);
        when(acceptingPayment.requestPayment()).thenReturn(true);
        when(app.getPaymentService()).thenReturn(acceptingPayment);
        orderController = new OrderController(app);

        // the AI service is a fake that delegates to aiBehaviour; everything else is the real code
        ExternalAIServiceClient aiService = o -> aiBehaviour.apply(o);
        SuggestionValidator validator = new SuggestionValidator(catalog);
        strategy = spy(new ResilientRecommendationStrategy(
                new AIRecommendationStrategy(aiService, validator),
                new LocalFallbackStrategy(orderController.getOrderSaver(), userManager, validator)));
        when(app.getRecommendationStrategy()).thenReturn(strategy);
    }

    // ---------- Given ----------

    @Given("the restaurant {string} with the menu:")
    public void theRestaurantWithTheMenu(String restaurantName, List<Map<String, String>> menu) {
        catalog.addRestaurant(new Restaurant(restaurantName, new Location("Biot", "Route des Colles", 930)));
        for (Map<String, String> line : menu) {
            DishCategory category = DishCategory.valueOf(line.get("category"));
            catalog.getRestaurant(restaurantName).addDish(new Dish(line.get("name"), 10, line.get("name") + " description", category));
        }
    }

    @Given("a customer who is ordering")
    public void aCustomerWhoIsOrdering() {
        customer = userManager.getUsers().findFirst().orElseThrow();
        Restaurant restaurant = catalog.getRestaurants().findFirst().orElseThrow();
        order = orderController.createOrder(customer, restaurant);
    }

    @Given("the order contains {string}")
    public void theOrderContains(String dishName) {
        order.addDish(findDish(dishName), 1);
    }

    @Given("the order contains no dish")
    public void theOrderContainsNoDish() {
        // the order is created empty in the background
    }

    @Given("the AI service suggests {string}")
    public void theAIServiceSuggests(String dishNames) {
        List<Dish> raw = Arrays.stream(dishNames.split(",\\s*")).map(this::findDish).toList();
        aiBehaviour = o -> raw;
    }

    @Given("the AI service fails")
    public void theAIServiceFails() {
        aiBehaviour = o -> {
            throw new IllegalStateException("AI service unavailable");
        };
    }

    @Given("the AI service does not answer within 2 seconds")
    public void theAIServiceDoesNotAnswerInTime() {
        aiBehaviour = o -> {
            try {
                Thread.sleep(10_000);
            } catch (InterruptedException e) {
                throw new IllegalStateException("interrupted by the timeout", e);
            }
            return List.of();
        };
    }

    @Given("{string} is the dish most frequently ordered with {string}")
    public void isTheDishMostFrequentlyOrderedWith(String dishName, String otherDishName) {
        // 2 past orders with both dishes, 1 past order with another companion
        saveOrderOfAnotherUser(otherDishName, dishName);
        saveOrderOfAnotherUser(otherDishName, dishName);
        saveOrderOfAnotherUser(otherDishName, "Bruschetta");
    }

    @Given("there is no order history")
    public void thereIsNoOrderHistory() {
        // nothing has been saved: the order saver is empty
    }

    // ---------- When ----------

    @When("the customer asks for recommendations")
    public void theCustomerAsksForRecommendations() {
        suggestions = orderController.getRecommendations(order);
    }

    // ---------- Then ----------

    @Then("{string} and {string} are suggested")
    public void twoDishesAreSuggested(String first, String second) {
        assertEquals(List.of(first, second), suggestedNames());
    }

    @Then("{string} is suggested by the local fallback")
    public void isSuggestedByTheLocalFallback(String dishName) {
        assertEquals(List.of(dishName), suggestedNames());
    }

    @Then("only {int} dish(es) is/are suggested")
    public void onlyDishesAreSuggested(Integer count) {
        assertEquals(count, suggestions.size());
    }

    @Then("the suggested dish is a {string}")
    public void theSuggestedDishIsA(String category) {
        assertEquals(DishCategory.valueOf(category), suggestions.getFirst().category());
    }

    @Then("{string} is not suggested")
    public void isNotSuggested(String dishName) {
        assertFalse(suggestedNames().contains(dishName));
    }

    @Then("no recommendation is shown")
    public void noRecommendationIsShown() {
        assertTrue(suggestions.isEmpty());
    }

    @Then("the order can still be completed")
    public void theOrderCanStillBeCompleted() {
        OrderValidation.chooseDeliveryAndValidate(orderController, order);
        orderController.processOrder(customer, order);
        assertEquals(1, orderController.getOrderSaver().getOrders(customer).count());
    }

    @Then("no recommendation is computed")
    public void noRecommendationIsComputed() {
        assertTrue(suggestions.isEmpty());
        verify(strategy, never()).suggest(any());
    }

    // ---------- helpers ----------

    private Dish findDish(String dishName) {
        return catalog.getRestaurants()
                .map(restaurant -> restaurant.getDish(dishName))
                .filter(dish -> dish != null)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown dish: " + dishName));
    }

    private List<String> suggestedNames() {
        return suggestions.stream().map(Dish::name).toList();
    }

    private void saveOrderOfAnotherUser(String... dishNames) {
        UserProfile other = userManager.getUsers().skip(1).findFirst().orElseThrow();
        Restaurant restaurant = catalog.getRestaurants().findFirst().orElseThrow();
        Order past = orderController.createOrder(other, restaurant);
        for (String name : dishNames) {
            past.addDish(findDish(name), 1);
        }
        orderController.getOrderSaver().saveOrder(past, ANY_DELIVERY, other);
    }
}
