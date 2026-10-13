package fr.pns.teamc.steat.recommendation;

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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RecommendationStrategyTest {

    private Order order;
    private Dish tiramisu;

    @BeforeEach
    void setUp() {
        UserProfile user = new UserManager().factory().createUser("test", new Location("Nice", "foo", 1));
        Restaurant restaurant = new Restaurant("Test", new Location("Nice", "foo", 1));
        order = new OrderController(null).createOrder(user, restaurant);
        tiramisu = new Dish("Tiramisu", 6, "Coffee and mascarpone", DishCategory.DESSERT);
    }

    // AI3 – a strategy receives the order and returns a list of suggested dishes
    @Test
    void testStrategyReturnsSuggestedDishes() {
        RecommendationStrategy strategy = mock(RecommendationStrategy.class);
        when(strategy.suggest(order)).thenReturn(List.of(tiramisu));

        List<Dish> suggestions = strategy.suggest(order);

        assertEquals(List.of(tiramisu), suggestions);
        verify(strategy).suggest(order);
    }

    // AI3 – a strategy can return no suggestion at all
    @Test
    void testStrategyCanReturnNoSuggestion() {
        RecommendationStrategy strategy = o -> List.of();

        assertTrue(strategy.suggest(order).isEmpty());
    }
}
