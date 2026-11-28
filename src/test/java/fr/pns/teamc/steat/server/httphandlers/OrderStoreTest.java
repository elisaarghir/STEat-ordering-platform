package fr.pns.teamc.steat.server.httphandlers;

import fr.pns.teamc.steat.app.Session;
import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.persistence.JsonFile;
import fr.pns.teamc.steat.user.UserManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderStoreTest {
    @Test
    @ResourceLock(Resources.SYSTEM_PROPERTIES)
    void restoresKnownDraftsAndPreservesDraftsWithMissingUsers(@TempDir Path directory) {
        var users = new UserManager(false);
        var customer = users.factory().createUser("Customer", new Location("Caluire-et-Cuire", "Rue de l'Oratoire", 0));
        var restaurant = new CatalogService(true).getRestaurant("Pasta Palace");
        var session = mock(Session.class);
        when(session.getUserManager()).thenReturn(users);
        when(session.getPreviousOrders(customer)).thenAnswer(call -> Stream.empty());
        when(session.getRestaurant(restaurant.getId())).thenReturn(restaurant);

        var savedOrder = new Order(restaurant).snapshot();
        var valid = new OrderStore.StoredEntry(UUID.randomUUID(), customer.id(), savedOrder);
        var orphaned = new OrderStore.StoredEntry(UUID.randomUUID(), UUID.randomUUID(), savedOrder);
        var file = new JsonFile<>(directory.resolve("draft-orders.json"), OrderStore.Data.class);
        file.write(new OrderStore.Data(List.of(orphaned, valid)));

        var previousPersistence = System.setProperty("steat.persistence", "true");
        var previousDataDirectory = System.setProperty("steat.dataDir", directory.toString());
        try {
            var store = new OrderStore(session);
            assertEquals(valid.order().id(), store.get(valid.id().toString()).order().getId());
            assertThrows(ApiException.class, () -> store.get(orphaned.id().toString()));

            var newDraft = store.add(customer, new Order(restaurant));
            assertTrue(file.read().entries().contains(orphaned));
            assertEquals(newDraft.id(), new OrderStore(session).get(newDraft.id().toString()).id());
        } finally {
            restoreProperty("steat.persistence", previousPersistence);
            restoreProperty("steat.dataDir", previousDataDirectory);
        }
    }

    private void restoreProperty(String key, String value) {
        if (value == null) System.clearProperty(key);
        else System.setProperty(key, value);
    }
}
