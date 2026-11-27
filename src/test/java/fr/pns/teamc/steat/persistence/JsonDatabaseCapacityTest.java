package fr.pns.teamc.steat.persistence;

import fr.pns.teamc.steat.capacityPolicy.FixedSlotCapacityPolicy;
import fr.pns.teamc.steat.capacityPolicy.OpeningHours;
import fr.pns.teamc.steat.capacityPolicy.TimeSlot;
import fr.pns.teamc.steat.capacityPolicy.WorkloadCapacityPolicy;
import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.catalog.RestaurantInfos;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.order.OrderSaver;
import fr.pns.teamc.steat.user.UserManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JsonDatabaseCapacityTest {
    @TempDir
    Path directory;

    @Test
    void initializesTheKitchenCapacityOfEachRestaurant() {
        var catalog = new CatalogService(true);
        new JsonDatabase(directory, catalog, new UserManager(true), new OrderSaver());
        var restaurants = catalog.getRestaurants().toList();
        assertEquals(3, restaurants.size());

        var noon = LocalDateTime.of(2026, 11, 27, 12, 0);
        for (var restaurant : restaurants) {
            assertInstanceOf(WorkloadCapacityPolicy.class, restaurant.getCapacityPolicy());
            assertEquals(2, restaurant.getPreparationSchedule().getNumberOfCooks());
            var dish = restaurant.getDishes().findFirst().orElseThrow();
            var order = new Order(restaurant);
            order.addDish(dish, 2);
            assertEquals(noon.plusMinutes(dish.preparationTime()), restaurant.getPreparationTime(order, noon));
        }
    }

    @Test
    void fillsMissingPoliciesInAnExistingDatabaseAndPreservesLocalSettings() {
        var catalog = new CatalogService(true);
        var file = new JsonFile<>(directory.resolve("coo.json"), JsonDatabase.Data.class);
        var noon = LocalDateTime.of(2026, 11, 27, 12, 0);
        var hours = new OpeningHours(LocalTime.NOON, LocalTime.of(14, 0), 3);
        var slot = new JsonDatabase.Slot(new TimeSlot(noon, noon.plusMinutes(30)), 4);

        var pasta = JsonDatabase.RestaurantData.from(catalog.getRestaurant("Pasta Palace"));
        var legacyPasta = new RestaurantInfos(UUID.randomUUID(), pasta.infos().name(),
                pasta.infos().restaurantType(), pasta.infos().location(), pasta.infos().dishes());
        var burger = JsonDatabase.RestaurantData.from(catalog.getRestaurant("Burger Kung"));
        var falafel = JsonDatabase.RestaurantData.from(catalog.getRestaurant("Falafel"));
        file.write(new JsonDatabase.Data(List.of(), List.of(
                new JsonDatabase.RestaurantData(legacyPasta, 5, 0, 10000, Map.of(), 0, null, List.of()),
                new JsonDatabase.RestaurantData(burger.infos(), 0, 0, 10000,
                        Map.of(DayOfWeek.FRIDAY, List.of(hours)), 3, null, List.of()),
                new JsonDatabase.RestaurantData(falafel.infos(), 0, 0, 10000,
                        Map.of(DayOfWeek.FRIDAY, List.of(hours)), 3, "FixedSlotCapacityPolicy", List.of(slot))),
                List.of()));

        var restored = new CatalogService(false);
        new JsonDatabase(directory, restored, new UserManager(false), new OrderSaver());

        assertEquals(5, restored.getRestaurant("Pasta Palace").getDiscount());
        assertEquals(legacyPasta.id(), restored.getRestaurant("Pasta Palace").getId());
        assertInstanceOf(WorkloadCapacityPolicy.class, restored.getRestaurant("Burger Kung").getCapacityPolicy());
        var schedule = restored.getRestaurant("Burger Kung").getOpeningSchedule();
        assertEquals(List.of(hours), schedule.getOpeningHours(DayOfWeek.FRIDAY));
        assertTrue(schedule.getOpeningHours(DayOfWeek.SATURDAY).isEmpty());
        var fixed = assertInstanceOf(FixedSlotCapacityPolicy.class, restored.getRestaurant("Falafel").getCapacityPolicy());
        assertEquals(Map.of(slot.slot(), slot.capacity()), fixed.getCapacitiesBySlot());
        assertEquals(2, file.read().restaurants().stream()
                .filter(restaurant -> "WorkloadCapacityPolicy".equals(restaurant.policy())).count());
    }
}
