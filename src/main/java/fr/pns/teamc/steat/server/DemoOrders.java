package fr.pns.teamc.steat.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.pns.teamc.steat.app.Session;
import fr.pns.teamc.steat.catalog.*;
import fr.pns.teamc.steat.delivery.*;
import fr.pns.teamc.steat.order.*;
import fr.pns.teamc.steat.other.Location;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.Logger;

/** Simule le restaurant et les livreurs uniquement pour le serveur de démonstration. */
final class DemoOrders implements AutoCloseable {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Logger LOG = Logger.getLogger(DemoOrders.class.getName());
    private final Session session;
    private final List<Simulation> simulations = new ArrayList<>();
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(task -> {
        var thread = new Thread(task, "demo-deliveries");
        thread.setDaemon(true);
        return thread;
    });

    private DemoOrders(Session session) { this.session = session; }

    static DemoOrders populate(Session session) throws IOException {
        var alice = session.getUserManager().getUsers().filter(u -> u.name().equals("Alice")).findFirst().orElseThrow();
        if (session.getPreviousOrders(alice).findAny().isPresent()) return null;
        var demo = new DemoOrders(session);
        // Delivery point L1
        var client = new Location("Caluire-et-Cuire", "Rue de l'Oratoire", 0, 45.784258, 4.840034);
        var restaurants = session.getCatalogService().getRestaurants()
                .sorted(Comparator.comparing(Restaurant::getName)).toList();
        var existing = request("order", "/orders", null);
        var routes = new HashMap<Restaurant, DemoRoute>();
        var statuses = List.of(DeliveryStatus.PENDING, DeliveryStatus.IN_PROGRESS, DeliveryStatus.SUCCESS,
                DeliveryStatus.FAILED, DeliveryStatus.PREPARING);
        for (int i = 0; i < statuses.size(); i++) {
            var restaurant = restaurants.get(i % restaurants.size());
            var status = statuses.get(i);
            var order = new Order(restaurant);
            order.addDish(restaurant.getDishes().findFirst().orElseThrow(), 2);
            if (!routes.containsKey(restaurant)) routes.put(restaurant, new DemoRoute(request("itinerary", "/itinerary/itinerary",
                    Map.of("origin", address(restaurant.getLocation()), "destination", address(client)))));
            String marker = "[demo Alice " + i + "] " + restaurant.getName();
            JsonNode delivery = null;
            for (var candidate : existing) {
                String state = candidate.path("status").asText();
                boolean compatible = status == DeliveryStatus.SUCCESS ||
                        (status == DeliveryStatus.PENDING || status == DeliveryStatus.PREPARING
                                ? state.equals("PENDING") : !state.equals("DELIVERED"));
                if (compatible && candidate.path("restaurantAddress").asText().equals(marker)
                        && candidate.path("restaurantLocation").equals(JSON.valueToTree(address(restaurant.getLocation())))
                        && candidate.path("userLocation").equals(JSON.valueToTree(address(client)))) delivery = candidate;
            }
            if (delivery == null) delivery = request("order", "/orders", Map.of(
                    "restaurantAddress", marker, "userAddress", client.road() + ", " + client.city(),
                    "restaurantLocation", address(restaurant.getLocation()), "userLocation", address(client),
                    "distance", 0, "price", 0, "estimatedDeliveryMinutes", 120));
            var info = new OrderInfos(new DeliveryInfos(LocalTime.now(), client, delivery.path("id").asText()),
                    order.getOrderItems(), alice, restaurant, status);
            demo.simulations.add(demo.new Simulation(info, delivery, routes.get(restaurant)));
        }
        // Les appels externes précèdent l'horloge finale pour garder les cinq états au lancement.
        demo.rebase(Instant.now());
        for (var simulation : demo.simulations) simulation.step(Instant.now());
        demo.rebase(Instant.now());
        session.populateOrders(demo.simulations.stream().map(s -> s.info).toList());
        demo.timer.scheduleWithFixedDelay(() -> demo.tick(Instant.now()), 1, 1, TimeUnit.SECONDS);
        return demo;
    }

    private void rebase(Instant now) {
        for (var s : simulations) {
            long preparation = s.info.kart().getFirst().dish().preparationTime() * 60L;
            s.info = s.info.withDeliveryStatus(s.initialStatus)
                    .withTiming(timing(s.initialStatus, preparation, (long) Math.ceil(s.route.seconds), now));
            if (s.initialStatus != DeliveryStatus.SUCCESS && s.initialStatus != DeliveryStatus.FAILED) s.finished = false;
        }
    }

    static OrderTiming timing(DeliveryStatus status, long prep, long travel, Instant now) {
        long elapsed = switch (status) {
            case PENDING -> 0;
            case PREPARING -> 60 + prep / 3;
            case IN_PROGRESS -> 60 + prep + travel / 3;
            case SUCCESS -> 60 + prep + travel + 600;
            case FAILED -> 60 + prep + travel / 2 + 300;
        };
        var sent = now.minusSeconds(elapsed);
        var departure = sent.plusSeconds(60 + prep);
        return new OrderTiming(sent, sent.plusSeconds(60), departure, departure.plusSeconds(travel),
                status == DeliveryStatus.FAILED ? departure.plusSeconds(travel / 2) : null);
    }

    void tick(Instant now) {
        for (var simulation : simulations) {
            try { simulation.step(now); }
            catch (IOException e) { LOG.warning("Simulation PS7 : " + e.getMessage()); }
        }
    }

    private final class Simulation {
        private OrderInfos info;
        private JsonNode delivery;
        private final DemoRoute route;
        private final DeliveryStatus initialStatus;
        private String courierId;
        private boolean finished;

        Simulation(OrderInfos info, JsonNode delivery, DemoRoute route) {
            this.info = info; this.delivery = delivery; this.route = route;
            this.initialStatus = info.deliveryStatus();
        }

        void step(Instant now) throws IOException {
            if (finished) return;
            var timing = info.timing();
            var status = timing.statusAt(now);
            String id = info.deliveryInfos().deliveryId();
            if (!now.isBefore(timing.deliveryStartedAt())) {
                if (delivery.path("status").asText().equals("PENDING")) {
                    if (courierId == null) courierId = request("courier", "/couriers",
                            Map.of("name", "Demo " + id, "phone", "0600000000")).path("id").asText();
                    request("courier", "/couriers/" + courierId + "/availability", Map.of("available", true));
                    var start = route.positionAt(0);
                    delivery = request("order", "/orders/" + id + "/accept",
                            Map.of("courierId", courierId, "lat", start.get("lat"), "long", start.get("long")));
                }
                if (delivery.path("status").asText().equals("ACCEPTED")) {
                    var at = status == DeliveryStatus.FAILED ? timing.failedAt() : now;
                    request("tracking", "/tracking/" + delivery.path("followId").asText() + "/position/update",
                            route.positionAt(Duration.between(timing.deliveryStartedAt(), at).toMillis() / 1000.0));
                    if (status == DeliveryStatus.SUCCESS) delivery = request("order", "/orders/" + id + "/deliver", Map.of());
                }
            }
            if (status != info.deliveryStatus()) {
                session.updateDelivery(new DeliveryEvent(info.deliveryInfos(),
                        status == DeliveryStatus.SUCCESS ? LocalTime.now() : null, status));
                info = info.withDeliveryStatus(status);
            }
            finished = status == DeliveryStatus.SUCCESS || status == DeliveryStatus.FAILED;
        }
    }

    @Override public void close() { timer.shutdownNow(); }

    private static Map<String, Object> address(Location location) {
        var address = new HashMap<String, Object>(Map.of(
                "streetNumber", location.number() > 0 ? String.valueOf(location.number()) : "", "streetName", location.road(),
                "postalCode", location.city().equals("Caluire-et-Cuire") ? "69300" : "69007", "city", location.city()));
        if (location.latitude() != null && location.longitude() != null) {
            address.put("latitude", location.latitude());
            address.put("longitude", location.longitude());
        }
        return address;
    }

    private static JsonNode request(String service, String path, Object body) throws IOException {
        String url = System.getProperty("ps7." + service + ".url", "http://localhost:" + switch (service) {
            case "order" -> 8003; case "itinerary" -> 8004; case "tracking" -> 8005; default -> 8006;
        });
        var request = HttpRequest.newBuilder(URI.create(url + path)).timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json");
        if (body == null) request.GET();
        else request.POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        try {
            var response = HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) throw new IOException(service + path + " HTTP " + response.statusCode());
            return JSON.readTree(response.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Simulation interrompue", e);
        }
    }
}
