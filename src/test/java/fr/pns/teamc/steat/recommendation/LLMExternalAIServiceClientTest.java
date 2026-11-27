package fr.pns.teamc.steat.recommendation;

import com.sun.net.httpserver.HttpServer;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.DishCategory;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class LLMExternalAIServiceClientTest {

    private HttpServer server;
    private int status;
    private String body;
    private long delayMs;
    private final AtomicReference<String> authHeader = new AtomicReference<>();
    private final AtomicReference<String> requestBody = new AtomicReference<>();
    private final AtomicInteger calls = new AtomicInteger();

    private final Dish pizza = new Dish("Pizza", 10, "pizza", DishCategory.MAIN);
    private final Dish tiramisu = new Dish("Tiramisu", 5, "dessert", DishCategory.DESSERT);
    private final Dish cola = new Dish("Cola", 3, "drink", DishCategory.DRINK);
    private Restaurant restaurant;
    private Order order; // pizza is in the cart: the candidates are [tiramisu, cola]

    @BeforeEach
    void setUp() throws IOException {
        restaurant = new Restaurant("PolyPizza", new Location("Biot", "Route", 1));
        restaurant.addDish(pizza);
        restaurant.addDish(tiramisu);
        restaurant.addDish(cola);
        order = new Order(restaurant);
        order.addDish(pizza, 1);

        status = 200;
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            calls.incrementAndGet();
            authHeader.set(exchange.getRequestHeaders().getFirst("Authorization"));
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            try { Thread.sleep(delayMs); } catch (InterruptedException ignored) { }
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private LLMExternalAIServiceClient client(String key, Duration timeout) {
        URI uri = URI.create("http://localhost:" + server.getAddress().getPort() + "/v1/chat/completions");
        return new LLMExternalAIServiceClient(uri, key, "test-model", timeout);
    }

    private LLMExternalAIServiceClient client() {
        return client(null, Duration.ofSeconds(1));
    }

    private static String answer(String content) {
        return "{\"choices\":[{\"message\":{\"content\":" + "\"" + content.replace("\"", "\\\"") + "\"}}]}";
    }

    @Test
    void returnsTheDishesChosenByNumber() {
        body = answer("[1, 2]");
        assertEquals(List.of(tiramisu, cola), client().getSuggestions(order));
    }

    @Test
    void ignoresNumbersOutsideTheListAndDuplicates() {
        body = answer("Sure! [7, 0, 2, 2]");
        assertEquals(List.of(cola), client().getSuggestions(order));
    }

    @Test
    void ignoresInventedDishNames() {
        body = answer("[\"Lamb Kofta\", \"Tzatziki Sauce\"]");
        assertEquals(List.of(), client().getSuggestions(order));
    }

    @Test
    void toleratesAMenuNameInsteadOfANumber() {
        body = answer("[\"tiramisu\", \"Sushi\"]");
        assertEquals(List.of(tiramisu), client().getSuggestions(order));
    }

    @Test
    void neverSuggestsADishAlreadyInTheCart() {
        body = answer("[\"Pizza\", 3]"); // 3 is outside the list [tiramisu, cola]
        assertEquals(List.of(), client().getSuggestions(order));
    }

    @Test
    void sendsOnlyTheCandidatesInTheNumberedList() {
        body = answer("[]");
        client().getSuggestions(order);
        String sent = requestBody.get();
        assertTrue(sent.contains("1. Tiramisu"));
        assertTrue(sent.contains("2. Cola"));
        assertFalse(sent.contains("1. Pizza"));
        assertTrue(sent.contains("PolyPizza"));
    }

    @Test
    void doesNotCallTheServiceWhenThereIsNoCandidate() {
        order.addDish(tiramisu, 1);
        order.addDish(cola, 1);
        body = answer("[1]");
        assertEquals(List.of(), client().getSuggestions(order));
        assertEquals(0, calls.get());
    }

    @Test
    void sendsTheApiKeyAsBearerToken() {
        body = answer("[]");
        client("secret", Duration.ofSeconds(1)).getSuggestions(order);
        assertEquals("Bearer secret", authHeader.get());
    }

    @Test
    void sendsNoAuthorizationHeaderWithoutKey() {
        body = answer("[]");
        client().getSuggestions(order);
        assertNull(authHeader.get());
    }

    @Test
    void failsOnHttpError() {
        status = 500;
        body = "{}";
        assertThrows(RuntimeException.class, () -> client().getSuggestions(order));
    }

    @Test
    void failsOnUnreadableAnswer() {
        body = answer("I do not know");
        assertThrows(RuntimeException.class, () -> client().getSuggestions(order));
    }

    @Test
    void failsOnUnexpectedJsonFormat() {
        body = "{\"hello\":1}";
        assertThrows(RuntimeException.class, () -> client().getSuggestions(order));
    }

    @Test
    void failsWhenTheServiceIsTooSlow() {
        body = answer("[1]");
        delayMs = 800;
        assertThrows(RuntimeException.class, () -> client(null, Duration.ofMillis(200)).getSuggestions(order));
    }

    @Test
    void failsWhenTheServiceIsDown() {
        LLMExternalAIServiceClient client = client(null, Duration.ofMillis(500));
        server.stop(0);
        assertThrows(RuntimeException.class, () -> client.getSuggestions(order));
    }

    private static UserTasteProfile habitsProfile() {
        return new UserTasteProfile(4, 18, 9, List.of("Pizza", "Cola"), List.of(DishCategory.MAIN));
    }

    @Test
    void promptContainsTheHabitsOfTheUser() {
        body = answer("[1]");
        client().getSuggestions(order, habitsProfile());
        String sent = requestBody.get();
        assertTrue(sent.contains("4 past orders"));
        assertTrue(sent.contains("average order price 18 EUR"));
        assertTrue(sent.contains("most ordered dishes [Pizza, Cola]"));
        assertTrue(sent.contains("Current cart total"));
    }

    @Test
    void promptHasNoHabitsForAUserWithoutHistory() {
        body = answer("[1]");
        client().getSuggestions(order, UserTasteProfile.EMPTY);
        assertFalse(requestBody.get().contains("Habits of the customer"));
        client().getSuggestions(order);
        assertFalse(requestBody.get().contains("Habits of the customer"));
    }

    @Test
    void answerIsStillValidatedAgainstTheCandidatesWithAProfile() {
        body = answer("[2, 9]");
        assertEquals(List.of(cola), client().getSuggestions(order, habitsProfile()));
    }
}
