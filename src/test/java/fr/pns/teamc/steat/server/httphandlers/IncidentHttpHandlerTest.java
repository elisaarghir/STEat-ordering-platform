package fr.pns.teamc.steat.server.httphandlers;

import com.fasterxml.jackson.databind.JsonNode;
import com.sun.net.httpserver.HttpServer;
import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.app.Session;
import fr.pns.teamc.steat.delivery.BadDeliveryEvent;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.DeliveryStatus;
import fr.pns.teamc.steat.monitoring.delivery.BadDeliveryMonitor;
import fr.pns.teamc.steat.order.OrderInfos;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.payment.PaymentService;
import fr.pns.teamc.steat.server.JaxsonUtils;
import fr.pns.teamc.steat.user.UserManager;
import fr.pns.teamc.steat.user.UserProfile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static fr.pns.teamc.steat.delivery.DeliveryFailureStatus.CLIENT_NOT_FOUND;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class IncidentHttpHandlerTest {
    private static final String DELIVERY_ID = "D1";
    private static final String STATUS = "/D1/status";
    private static final String RESOLVE = "/D1/resolve";
    private static final String CANCEL = "{\"action\":\"CANCEL\"}";
    private static final String REFUND = "{\"action\":\"REFUND\"}";

    private final PaymentService payment = mock(PaymentService.class);
    private final BadDeliveryMonitor monitor = new BadDeliveryMonitor(payment);
    private HttpServer server;
    private HttpClient client;
    private String baseUrl;
    private UserProfile customer;
    private UserProfile otherCustomer;
    private DeliveryInfos delivery;

    @BeforeEach
    void startServer() throws Exception {
        var users = new UserManager(false);
        var location = new Location("Caluire-et-Cuire", "Rue de l'Oratoire", 0);
        customer = users.factory().createUser("Customer", location);
        otherCustomer = users.factory().createUser("Other customer", location);
        delivery = new DeliveryInfos(LocalTime.NOON, location, DELIVERY_ID);
        var completed = new DeliveryInfos(LocalTime.NOON, location, "D2");

        var app = mock(App.class);
        when(app.getBadDeliveryMonitor()).thenReturn(monitor);
        var session = spy(new Session(app));
        doReturn(users).when(session).getUserManager();
        doAnswer(call -> Stream.of(
                new OrderInfos(delivery, List.of(), customer, null, DeliveryStatus.IN_PROGRESS),
                new OrderInfos(completed, List.of(), customer, null, DeliveryStatus.SUCCESS)))
                .when(session).getPreviousOrders(customer);
        doAnswer(call -> Stream.empty()).when(session).getPreviousOrders(otherCustomer);

        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(IncidentHttpHandler.BASE_PATH, new IncidentHttpHandler(session));
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + IncidentHttpHandler.BASE_PATH;
        client = HttpClient.newHttpClient();
    }

    @AfterEach
    void stopServer() {
        if (client != null) client.close();
        if (server != null) server.stop(0);
    }

    @Test
    void cancelsAndReturnsTheResolutionToTheCustomer() throws Exception {
        when(payment.askForRefund()).thenReturn(true);
        assertTrue(send(STATUS, null, customer.id().toString(), 200).get("status").isNull());

        var response = send(RESOLVE, CANCEL, customer.id().toString(), 200);

        assertEquals(DELIVERY_ID, response.get("deliveryId").asText());
        assertEquals("CANCELLED_REFUNDED", response.get("status").asText());
        assertEquals(response, send(STATUS, null, customer.id().toString(), 200));
        assertError(RESOLVE, CANCEL, customer.id().toString(), 409, "already exists");
        assertError(RESOLVE, REFUND, customer.id().toString(), 409, "already been refunded");
        verify(payment).askForRefund();
    }

    @Test
    void explainsARefusedRefundAndAllowsRetry() throws Exception {
        when(payment.askForRefund()).thenReturn(false, false, true);

        assertError(RESOLVE, CANCEL, customer.id().toString(), 402, "You can try again");
        assertEquals("REFUND_FAILED", send(STATUS, null, customer.id().toString(), 200).get("status").asText());
        assertError(RESOLVE, REFUND, customer.id().toString(), 402, "You can try again");
        assertEquals("CANCELLED_REFUNDED", send(RESOLVE, REFUND, customer.id().toString(), 200).get("status").asText());
        verify(payment, times(3)).askForRefund();
    }

    @Test
    void refusesRefundsWithoutAnEligibleIncident() throws Exception {
        assertError(RESOLVE, REFUND, customer.id().toString(), 409, "no failed refund");
        monitor.onBadDelivery(new BadDeliveryEvent(delivery, CLIENT_NOT_FOUND));

        assertError(RESOLVE, REFUND, customer.id().toString(), 409, "customer was absent");
        assertError("/D2/resolve", CANCEL, customer.id().toString(), 409, "cannot be cancelled");
        verifyNoInteractions(payment);
    }

    @Test
    void checksTheCustomerAndTheirOrderBeforeResolving() throws Exception {
        assertError(RESOLVE, CANCEL, null, 400, "X-User-Id header is required");
        assertError(RESOLVE, CANCEL, "invalid", 400, "valid UUID");
        assertError(RESOLVE, CANCEL, UUID.randomUUID().toString(), 404, "Customer not found");
        assertError(RESOLVE, CANCEL, otherCustomer.id().toString(), 404, "Order not found for this customer");
        assertError("/does-not-exist/resolve", CANCEL, customer.id().toString(), 404, "Order not found for this customer");
        verifyNoInteractions(payment);
    }

    @Test
    void explainsInvalidRoutesMethodsAndBodies() throws Exception {
        String userId = customer.id().toString();
        assertError(RESOLVE, null, userId, 405, "use POST");
        assertError(STATUS, CANCEL, userId, 405, "use GET");
        assertError("/D1/other", CANCEL, userId, 404, "Unknown incident route");
        assertError("/D%201/resolve", CANCEL, userId, 400, "Invalid delivery ID");
        assertError(RESOLVE, "{", userId, 400, "Invalid or missing JSON body");
        assertError(RESOLVE, "{}", userId, 400, "Action must be CANCEL or REFUND");
        assertError(RESOLVE, "{\"action\":\"CANCELLED_REFUNDED\"}", userId, 400, "Action must be CANCEL or REFUND");
        verifyNoInteractions(payment);
    }

    private void assertError(String path, String body, String userId, int status, String message) throws Exception {
        var result = send(path, body, userId, status);
        assertTrue(result.get("error").asText().contains(message), result.toString());
    }

    private JsonNode send(String path, String body, String userId, int status) throws Exception {
        var request = HttpRequest.newBuilder(URI.create(baseUrl + path));
        if (userId != null) request.header("X-User-Id", userId);
        if (body != null) request.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body));
        var response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(status, response.statusCode(), response.body());
        assertTrue(response.headers().firstValue("Content-Type").orElseThrow().startsWith("application/json"));
        return JaxsonUtils.fromJson(response.body(), JsonNode.class);
    }
}
