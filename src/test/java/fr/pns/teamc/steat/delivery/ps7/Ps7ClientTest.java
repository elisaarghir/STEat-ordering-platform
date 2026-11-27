package fr.pns.teamc.steat.delivery.ps7;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class Ps7ClientTest {

    private record Answer(int status, String body) {}

    private record Received(String method, String path, String body) {}

    private HttpServer fakePs7;
    private final Map<String, Answer> answers = new ConcurrentHashMap<>();
    private volatile Received received;
    private Ps7Client client;

    private final Ps7DeliveryRequest deliveryRequest = new Ps7DeliveryRequest(
            List.of(new Ps7DeliveryRequest.Item("Falafel Plate", 2)),
            new Ps7Address("1", "Rue d'Aubernon", "06600", "Antibes"),
            new Ps7Address("930", "Route des Colles", "06410", "Biot"),
            15, null);

    @BeforeEach
    void startFakePs7() throws IOException {
        fakePs7 = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        fakePs7.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String path = exchange.getRequestURI().getPath();
            received = new Received(exchange.getRequestMethod(), path, body);
            Answer answer = answers.getOrDefault(path, new Answer(404, "\"Not found\""));
            byte[] bytes = answer.body().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(answer.status(), bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        fakePs7.start();
        String url = "http://localhost:" + fakePs7.getAddress().getPort();
        client = new Ps7Client(url + "/core", url + "/order/");
    }

    @AfterEach
    void stopFakePs7() {
        fakePs7.stop(0);
    }

    @Test
    void testRequestQuoteSendsTheDeliveryToCore() throws IOException {
        answers.put("/core/delivery/request", new Answer(200,
                "{\"id\":\"q-1\",\"price\":4.5,\"currency\":\"EUR\",\"estimatedDeliveryMinutes\":25,"
                        + "\"distanceMeters\":1830.0,\"validUntil\":\"2026-11-27T12:10:00Z\",\"createdAt\":\"2026-11-27T12:00:00Z\"}"));

        Ps7Quote quote = client.requestQuote(deliveryRequest);

        assertEquals(new Ps7Quote("q-1", 4.5, "EUR", 25, 1830.0, "2026-11-27T12:10:00Z", null), quote);
        assertEquals("POST", received.method());
        JsonNode sent = new ObjectMapper().readTree(received.body());
        assertEquals("Falafel Plate", sent.at("/items/0/name").asText());
        assertEquals(2, sent.at("/items/0/quantity").asInt());
        assertEquals("06600", sent.at("/restaurantAddress/postalCode").asText());
        assertEquals("Route des Colles", sent.at("/userAddress/streetName").asText());
        assertEquals("930", sent.at("/userAddress/streetNumber").asText());
        assertEquals(15, sent.get("preparationTimeMinutes").asInt());
    }

    @Test
    void testAcceptQuoteCreatesTheJob() {
        answers.put("/core/quotes/q-1/accept", new Answer(200,
                "{\"id\":\"8f14e45f-ceea-467f-a0e6-5e2b1c3d4a7b\",\"status\":\"PENDING\",\"deliverBy\":\"2026-11-27T12:40:00Z\",\"price\":4.5}"));

        Ps7Job job = client.acceptQuote("q-1");

        assertEquals("8f14e45f-ceea-467f-a0e6-5e2b1c3d4a7b", job.id());
        assertEquals(Ps7Job.PENDING, job.status());
        assertEquals("2026-11-27T12:40:00Z", job.deliverBy());
        assertEquals("POST", received.method());
    }

    @Test
    void testGetOrderReadsTheJobFromOrder() {
        answers.put("/order/orders/job-1", new Answer(200,
                "{\"id\":\"job-1\",\"status\":\"DELIVERED\",\"courierId\":\"c-1\",\"followId\":\"f-1\","
                        + "\"deliverBy\":\"2026-11-27T12:40:00Z\",\"deliveredAt\":\"2026-11-27T12:35:00Z\",\"distance\":1830}"));

        Ps7Job job = client.getOrder("job-1");

        assertEquals(new Ps7Job("job-1", Ps7Job.DELIVERED, "c-1", "f-1", "2026-11-27T12:40:00Z", "2026-11-27T12:35:00Z", null, null), job);
        assertEquals("GET", received.method());
    }

    @Test
    void testGetOrderReadsAFailedJob() {
        answers.put("/order/orders/job-2", new Answer(200,
                "{\"id\":\"job-2\",\"status\":\"FAILED\",\"failureReason\":\"CLIENT_NOT_FOUND\",\"failedAt\":\"2026-11-27T12:45:00Z\"}"));

        Ps7Job job = client.getOrder("job-2");

        assertEquals(Ps7Job.FAILED, job.status());
        assertEquals("CLIENT_NOT_FOUND", job.failureReason());
    }

    @Test
    void testErrorOfPs7KeepsTheStatusAndTheMessage() {
        answers.put("/order/orders/unknown", new Answer(404, "\"Order 'unknown' not found.\""));

        Ps7Exception exception = assertThrows(Ps7Exception.class, () -> client.getOrder("unknown"));

        assertEquals(404, exception.status());
        assertFalse(exception.unreachable());
        assertTrue(exception.getMessage().contains("Order 'unknown' not found."));
    }

    @Test
    void testExpiredQuoteIsAConflict() {
        answers.put("/core/quotes/q-old/accept", new Answer(409, "\"Quote 'q-old' has expired.\""));

        Ps7Exception exception = assertThrows(Ps7Exception.class, () -> client.acceptQuote("q-old"));

        assertEquals(409, exception.status());
    }

    @Test
    void testUnreadableAnswerIsAnError() {
        answers.put("/order/orders/job-3", new Answer(200, "<html>oops</html>"));

        Ps7Exception exception = assertThrows(Ps7Exception.class, () -> client.getOrder("job-3"));

        assertTrue(exception.getMessage().contains("cannot be read"));
    }

    @Test
    void testPs7DownIsUnreachable() {
        int port = fakePs7.getAddress().getPort();
        fakePs7.stop(0);

        Ps7Exception exception = assertThrows(Ps7Exception.class, () -> client.getOrder("job-1"));

        assertTrue(exception.unreachable());
        assertTrue(exception.getMessage().contains(String.valueOf(port)));
    }

    @Test
    void testIdsAreEncodedInTheUrl() {
        answers.put("/order/orders/a b", new Answer(200, "{\"id\":\"a b\",\"status\":\"PENDING\"}"));

        assertEquals("a b", client.getOrder("a b").id());
    }

    @Test
    void testBadArgumentsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> client.requestQuote(null));
        assertThrows(IllegalArgumentException.class, () -> client.acceptQuote(" "));
        assertThrows(IllegalArgumentException.class, () -> client.getOrder(null));
        assertThrows(IllegalArgumentException.class, () -> new Ps7Client("", "http://localhost:8003"));
        assertThrows(IllegalArgumentException.class, () -> new Ps7Client("http://localhost:8000", null));
    }
}
