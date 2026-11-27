package fr.pns.teamc.steat.persistence;

import fr.pns.teamc.steat.app.Session;
import fr.pns.teamc.steat.catalog.*;
import fr.pns.teamc.steat.capacityPolicy.*;
import fr.pns.teamc.steat.delivery.*;
import fr.pns.teamc.steat.order.*;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.user.*;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.util.*;

public final class JsonDatabase {
    public record UserData(UUID id, String name, Location location, UUID restaurantId) {}
    public record Slot(TimeSlot slot, int capacity) {}
    public record RestaurantData(RestaurantInfos infos, int discount, int loyaltyAmount, int loyaltyFrequency,
                                 Map<DayOfWeek, List<OpeningHours>> hours, int cooks, String policy, List<Slot> slots) {
        static RestaurantData from(Restaurant r) {
            var hours = new EnumMap<DayOfWeek, List<OpeningHours>>(DayOfWeek.class);
            for (var day : DayOfWeek.values()) hours.put(day, r.getOpeningSchedule().getOpeningHours(day));
            var policy = r.getCapacityPolicy();
            var slots = policy instanceof FixedSlotCapacityPolicy fixed ? fixed.getCapacitiesBySlot().entrySet().stream()
                    .map(e -> new Slot(e.getKey(), e.getValue())).toList() : List.<Slot>of();
            return new RestaurantData(RestaurantInfos.from(r), r.getDiscount(), r.getLoyaltyAmount(), r.getLoyaltyFrequency(),
                    hours, r.getPreparationSchedule().getNumberOfCooks(), policy == null ? null : policy.getClass().getSimpleName(), slots);
        }
        Restaurant restore() {
            var r = new Restaurant(infos.id(), infos.name(), infos.restaurantType(), infos.location());
            infos.dishes().forEach(r::addDish);
            r.addDiscount(discount); r.addLoyaltyDiscount(loyaltyAmount, loyaltyFrequency);
            hours.forEach(r::setOpeningHours);
            if (cooks > 0) r.getPreparationSchedule().ensureNumberOfCooks(cooks);
            if ("WorkloadCapacityPolicy".equals(policy)) r.setCapacityPolicy(new WorkloadCapacityPolicy());
            else if ("FixedSlotCapacityPolicy".equals(policy)) {
                var capacities = new LinkedHashMap<TimeSlot, Integer>();
                slots.forEach(s -> capacities.put(s.slot(), s.capacity()));
                r.setCapacityPolicy(new FixedSlotCapacityPolicy(capacities));
            } else if (policy != null) throw new IllegalArgumentException("Unknown capacity policy: " + policy);
            return r;
        }
    }
    public record SavedOrder(DeliveryInfos deliveryInfos, UUID userId, Order.Data order,
                             DeliveryStatus status, OrderTiming timing) {}
    public record Data(List<UserData> users, List<RestaurantData> restaurants, List<SavedOrder> orders) {}

    private final Session session;
    private final JsonFile<Data> file;

    public JsonDatabase(Session session, Path directory) {
        this.session = session;
        file = new JsonFile<>(directory.resolve("coo.json"), Data.class);
        if (file.exists()) {
            var data = file.read();
            session.getCatalogService().restore(data.restaurants().stream().map(RestaurantData::restore).toList());
            session.getUserManager().restore(data.users().stream().map(u -> UserFactory.restore(u.id(), u.name(), u.location(),
                    u.restaurantId() == null ? null : RestaurantInfos.from(session.getRestaurant(u.restaurantId())))).toList());
            restoreOrders(data.orders());
        } else {
            restoreOrders(List.of(JsonFile.readResource("/initial/orders.json", SavedOrder[].class)));
            save();
        }
        session.getUserManager().onChange(this::save);
        session.getCatalogService().onChange(this::save);
        session.getOrderSaver().onChange(this::save);
    }

    private void restoreOrders(List<SavedOrder> saved) {
        session.getOrderSaver().restore(saved.stream().map(o -> {
            var order = o.order().restore(session.getRestaurant(o.order().restaurantId()));
            var user = session.getUserManager().findById(o.userId()).orElseThrow();
            return new OrderInfos(o.deliveryInfos(), order.getOrderItems(), user, order.getRestaurant(), o.status(), o.timing());
        }).toList());
    }

    public synchronized void save() {
        var users = session.getUserManager().getUsers().map(u -> new UserData(u.id(), u.name(), u.location(),
                u.restaurantInfos() == null ? null : u.restaurantInfos().id())).toList();
        var restaurants = session.getCatalogService().getRestaurants().map(RestaurantData::from).toList();
        var orders = session.getOrderSaver().all().stream().map(o -> new SavedOrder(o.deliveryInfos(), o.userProfile().id(),
                o.kart().getFirst().order().snapshot(), o.deliveryStatus(), o.timing())).toList();
        file.write(new Data(users, restaurants, orders));
    }
}
