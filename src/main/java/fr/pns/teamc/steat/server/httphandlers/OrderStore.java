package fr.pns.teamc.steat.server.httphandlers;

import fr.pns.teamc.steat.app.Session;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.order.OrderInfos;
import fr.pns.teamc.steat.user.UserProfile;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class OrderStore {

    public record Entry(UUID id, UserProfile user, Order order) {}

    private final Map<UUID, Entry> entries = new ConcurrentHashMap<>();
    private final Session session;

    public OrderStore(Session session) {
        this.session = session;
    }

    Entry add(UserProfile user, Order order) {
        Entry entry = new Entry(UUID.randomUUID(), user, order);
        entries.put(entry.id(), entry);
        return entry;
    }

    Entry get(String rawId) {
        UUID id;
        try {
            id = UUID.fromString(rawId);
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpUtils.BAD_REQUEST_CODE, "Invalid order id (UUID expected)");
        }
        Entry entry = entries.get(id);
        if (entry == null) {
            throw new ApiException(HttpUtils.NOT_FOUND_CODE, "Order not found");
        }
        return entry;
    }

    OrderInfos saved(Entry entry) {
        return session.getPreviousOrders(entry.user())
                .filter(infos -> infos.kart().equals(entry.order().getOrderItems()))
                .findFirst()
                .orElse(null);
    }

    OrderResponse toResponse(Entry entry) {
        return OrderResponse.from(entry, saved(entry));
    }
}
