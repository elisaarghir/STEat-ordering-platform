package fr.pns.teamc.steat.recommendation;

import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.order.OrderController.Order;

import java.util.List;

/**
 * Asks the external AI service for raw suggestions, then keeps only the valid ones.
 * Failures of the external service are not handled here: they are propagated,
 * ResilientRecommendationStrategy is in charge of the fallback.
 */
public class AIRecommendationStrategy implements RecommendationStrategy {

    private final ExternalAIServiceClient aiServiceClient;
    private final SuggestionValidator validator;

    public AIRecommendationStrategy(ExternalAIServiceClient aiServiceClient, SuggestionValidator validator) {
        this.aiServiceClient = aiServiceClient;
        this.validator = validator;
    }

    @Override
    public List<Dish> suggest(Order order) {
        List<Dish> rawSuggestions = aiServiceClient.getSuggestions(order);
        return validator.validate(order, rawSuggestions);
    }
}