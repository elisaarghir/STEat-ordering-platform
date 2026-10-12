package fr.pns.teamc.steat.recommendation;

import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.order.OrderController.Order;

import java.util.List;

public interface ExternalAIServiceClient {
    List<Dish> getSuggestions(Order order);
}