package fr.pns.teamc.steat.recommendation;

import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.DishCategory;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.user.UserManager;
import fr.pns.teamc.steat.user.UserProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class UserAwareRecommendationTest {

    private final Dish pizza = new Dish("Pizza", 10, "pizza", DishCategory.MAIN);
    private final Dish cola = new Dish("Cola", 2, "drink", DishCategory.DRINK);
    private Restaurant restaurant;
    private SuggestionValidator validator;
    private UserProfile alice;
    private UserTasteProfileProvider provider;
    private Order order;

    @BeforeEach
    void setUp() {
        restaurant = new Restaurant("PolyPizza", new Location("Biot", "Route", 1));
        restaurant.addDish(pizza);
        restaurant.addDish(cola);
        CatalogService catalog = new CatalogService(false);
        catalog.addRestaurant(restaurant);
        validator = new SuggestionValidator(catalog);
        alice = new UserManager().factory().createUser("UAlice", new Location("Biot", "Route", 1));
        provider = new UserTasteProfileProvider(new OrderController(null).getOrderSaver());
        order = new Order(restaurant);
        order.addDish(pizza, 1);
    }

    /** Records the profile it receives. */
    private static class RecordingClient implements ExternalAIServiceClient {
        final AtomicReference<UserTasteProfile> received = new AtomicReference<>();
        final Dish answer;
        RecordingClient(Dish answer) { this.answer = answer; }
        @Override public List<Dish> getSuggestions(Order order) { return List.of(answer); }
        @Override public List<Dish> getSuggestions(Order order, UserTasteProfile profile) {
            received.set(profile);
            return List.of(answer);
        }
    }

    @Test
    void aiStrategyGivesTheProfileOfTheUserToTheClient() {
        RecordingClient client = new RecordingClient(cola);
        var strategy = new AIRecommendationStrategy(client, validator, provider);
        assertEquals(List.of(cola), strategy.suggest(alice, order));
        assertNotNull(client.received.get());
    }

    @Test
    void aiStrategyWithoutProviderIgnoresTheUser() {
        RecordingClient client = new RecordingClient(cola);
        var strategy = new AIRecommendationStrategy(client, validator);
        assertEquals(List.of(cola), strategy.suggest(alice, order));
        assertNull(client.received.get());
    }

    @Test
    void resilientStrategyForwardsTheUserToThePrimary() {
        RecordingClient client = new RecordingClient(cola);
        var resilient = new ResilientRecommendationStrategy(
                new AIRecommendationStrategy(client, validator, provider), o -> List.of());
        assertEquals(List.of(cola), resilient.suggest(alice, order));
        assertNotNull(client.received.get());
    }

    @Test
    void resilientStrategyStillFallsBackWhenTheAIFailsWithAUser() {
        ExternalAIServiceClient failing = o -> { throw new IllegalStateException("down"); };
        var resilient = new ResilientRecommendationStrategy(
                new AIRecommendationStrategy(failing, validator, provider), o -> List.of(cola));
        assertEquals(List.of(cola), resilient.suggest(alice, order));
    }
}
