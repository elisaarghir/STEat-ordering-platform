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

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ResilientRecommendationStrategyTest {

    private static final Duration SHORT_TIMEOUT = Duration.ofMillis(200);

    private Order order;
    private Dish tiramisu;
    private Dish cola;
    private RecommendationStrategy primary;
    private RecommendationStrategy fallback;
    private ResilientRecommendationStrategy strategy;

    @BeforeEach
    void setUp() {
        UserProfile user = new UserManager().factory().createUser("test", new Location("Nice", "foo", 1));
        Restaurant restaurant = new Restaurant("Test", new Location("Nice", "foo", 1));
        order = new OrderController(null).createOrder(user, restaurant);
        tiramisu = new Dish("Tiramisu", 6, "Coffee and mascarpone", DishCategory.DESSERT);
        cola = new Dish("Cola", 3, "Soft drink", DishCategory.DRINK);
        primary = mock(RecommendationStrategy.class);
        fallback = mock(RecommendationStrategy.class);
        strategy = new ResilientRecommendationStrategy(primary, fallback, SHORT_TIMEOUT);
    }

    // AI3 – when the AI path gives suggestions, they are returned and the fallback is not used
    @Test
    void testPrimarySuggestionsAreReturned() {
        when(primary.suggest(order)).thenReturn(List.of(tiramisu));

        assertEquals(List.of(tiramisu), strategy.suggest(order));
        verify(fallback, never()).suggest(order);
    }

    // AI3 – when the AI path gives nothing valid (empty result), the fallback is used
    @Test
    void testFallbackIsUsedWhenPrimaryReturnsNothing() {
        when(primary.suggest(order)).thenReturn(List.of());
        when(fallback.suggest(order)).thenReturn(List.of(cola));

        assertEquals(List.of(cola), strategy.suggest(order));
    }

    // AI3 – when the AI path returns null, the fallback is used
    @Test
    void testFallbackIsUsedWhenPrimaryReturnsNull() {
        when(primary.suggest(order)).thenReturn(null);
        when(fallback.suggest(order)).thenReturn(List.of(cola));

        assertEquals(List.of(cola), strategy.suggest(order));
    }

    // AI3 – when the external service fails (exception), the fallback is used
    @Test
    void testFallbackIsUsedWhenPrimaryFails() {
        when(primary.suggest(order)).thenThrow(new IllegalStateException("AI service down"));
        when(fallback.suggest(order)).thenReturn(List.of(cola));

        assertEquals(List.of(cola), strategy.suggest(order));
    }

    // AI3 – when the external service is too slow (timeout), the fallback is used without waiting for it
    @Test
    void testFallbackIsUsedWhenPrimaryTimesOut() {
        when(primary.suggest(order)).thenAnswer(invocation -> {
            Thread.sleep(5_000);
            return List.of(tiramisu);
        });
        when(fallback.suggest(order)).thenReturn(List.of(cola));

        long start = System.nanoTime();
        List<Dish> result = strategy.suggest(order);
        long elapsedMillis = (System.nanoTime() - start) / 1_000_000;

        assertEquals(List.of(cola), result);
        assertTrue(elapsedMillis < 2_000, "the call must stop at the timeout, took " + elapsedMillis + " ms");
    }

    // AI3 – when both the AI path and the fallback give nothing, no recommendation is shown
    @Test
    void testNoRecommendationWhenEverythingGivesNothing() {
        when(primary.suggest(order)).thenReturn(List.of());
        when(fallback.suggest(order)).thenReturn(List.of());

        assertTrue(strategy.suggest(order).isEmpty());
    }

    // AI3 – the recommendation can never fail the order: if both paths throw, the result is empty
    @Test
    void testNeverThrowsWhenBothPathsFail() {
        when(primary.suggest(order)).thenThrow(new IllegalStateException("AI service down"));
        when(fallback.suggest(order)).thenThrow(new IllegalStateException("fallback broken"));

        assertTrue(strategy.suggest(order).isEmpty());
    }

    // AI3 – the default timeout is 2 seconds
    @Test
    void testDefaultTimeoutIsTwoSeconds() {
        assertEquals(Duration.ofSeconds(2), ResilientRecommendationStrategy.DEFAULT_TIMEOUT);
    }

    // AI3 – the constructor without timeout works and returns the primary suggestions
    @Test
    void testConstructorWithDefaultTimeout() {
        when(primary.suggest(order)).thenReturn(List.of(tiramisu));

        assertEquals(List.of(tiramisu), new ResilientRecommendationStrategy(primary, fallback).suggest(order));
    }
}
