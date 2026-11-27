package fr.pns.teamc.steat.server.httphandlers;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.catalog.*;
import fr.pns.teamc.steat.delivery.*;
import fr.pns.teamc.steat.order.*;
import fr.pns.teamc.steat.persistence.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class JsonPersistenceTest {
    @TempDir Path directory;

    @Test void usersCatalogPaidOrdersAndDraftsSurviveAProcessRestart() throws Exception {
        assertEquals(0, process("write"));
        String snapshot = Files.readString(directory.resolve("coo.json"));
        Path drafts = directory.resolve("draft-orders.json");
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        var legacy = mapper.readTree(drafts.toFile());
        legacy.path("entries").forEach(e -> ((com.fasterxml.jackson.databind.node.ObjectNode) e).put("deliveryId", "legacy-id"));
        Files.writeString(drafts, mapper.writeValueAsString(legacy));
        String draftSnapshot = Files.readString(drafts);
        assertEquals(0, process("read"));
        assertEquals(draftSnapshot, Files.readString(drafts), "Reading a draft must not rewrite its file");
        assertEquals(snapshot, Files.readString(directory.resolve("coo.json")), "Loading must not recreate demo data");
    }

    @Test void invalidJsonIsReportedAndKeptUntouched() {
        Path path = directory.resolve("broken.json");
        assertDoesNotThrow(() -> Files.writeString(path, "{broken"));
        assertThrows(java.io.UncheckedIOException.class, () -> new JsonFile<>(path, JsonDatabase.Data.class).read());
        assertEquals("{broken", assertDoesNotThrow(() -> Files.readString(path)));
    }

    private int process(String mode) throws Exception {
        var command = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-ea", "-cp", System.getProperty("java.class.path"), Fixture.class.getName(), mode, directory.toString());
        var process = command.redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes());
        int exit = process.waitFor();
        assertEquals(0, exit, output);
        return exit;
    }

    public static class Fixture {
        public static void main(String[] args) throws Exception {
            Path directory = Path.of(args[1]);
            System.setProperty("steat.dataDir", directory.toString());
            System.setProperty("steat.persistence", "true");
            var session = App.createSession();
            new JsonDatabase(session, directory);
            var alice = session.getUserManager().getUsers().filter(u -> u.name().equals("Alice")).findFirst().orElseThrow();
            var history = session.getPreviousOrders(alice).toList();
            assert history.size() == 5;
            assert history.stream().allMatch(o -> o.deliveryStatus() == DeliveryStatus.SUCCESS);
            assert history.getFirst().timing().sentAt().equals(Instant.parse("2026-10-21T11:30:00Z"));
            var bob = session.getUserManager().getUsers().filter(u -> u.name().equals("Bob")).findFirst().orElseThrow();
            var restaurant = session.getCatalogService().getRestaurant("Pasta Palace");
            var store = new OrderStore(session);
            if (args[0].equals("write")) {
                var staff = session.getUserManager().factory().createStaff("Staff", alice.location(), RestaurantInfos.from(restaurant));
                session.getCatalogService().addDish(staff, new Dish("Persisted dish", 42, "Test", 5, DishCategory.MAIN));
                session.getCatalogService().addDiscount(staff, 10);
                var entry = store.add(bob, session.order(bob, restaurant));
                entry.order().addDish(restaurant.getDish("Persisted dish"), 2);
                var delivery = new DeliveryInfos(LocalTime.NOON, bob.location(), "ps7-id");
                session.getOrderSaver().saveOrder(entry.order(), delivery, bob);
                session.getOrderSaver().onDeliveryUpdate(new DeliveryEvent(delivery, null, DeliveryStatus.PREPARING));
                store.toResponse(entry);
                session.getCatalogService().addDiscount(staff, 20);
                var draft = store.add(bob, session.order(bob, restaurant));
                draft.order().addDish(restaurant.getDish("Persisted dish"), 3);
                Files.writeString(directory.resolve("ids.txt"), alice.id() + "\n" + restaurant.getId() + "\n" + entry.id() + "\n" + draft.id());
            } else {
                var ids = Files.readAllLines(directory.resolve("ids.txt"));
                assert alice.id().toString().equals(ids.get(0));
                assert restaurant.getId().toString().equals(ids.get(1));
                assert session.getUserManager().getUsers().count() == 8;
                assert restaurant.getDishes().count() == 3;
                assert restaurant.getDiscount() == 20;
                var saved = session.getPreviousOrders(bob).findFirst().orElseThrow();
                assert saved.deliveryStatus() == DeliveryStatus.PREPARING;
                var entry = store.get(ids.get(2));
                store.toResponse(entry);
                assert store.saved(entry).deliveryInfos().deliveryId().equals("ps7-id");
                assert entry.order().getOrderItems().getFirst().getTotalPrice() == 75;
                assert store.get(ids.get(3)).order().getOrderItems().getFirst().amount() == 3;
            }
        }
    }
}
