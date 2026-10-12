package fr.pns.teamc.steat.recommendation;

import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.order.OrderController.Order;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Isolates the rest of the application from the AI path.
 * The primary strategy (AI) is always called first, in its own thread, and we wait for it
 * at most "timeout". On exception, timeout or empty result, the fallback strategy is used instead.
 * suggest never throws: if everything fails, it returns an empty list (no recommendation).
 */
public class ResilientRecommendationStrategy implements RecommendationStrategy {

    static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(2);

    private final RecommendationStrategy primary;
    private final RecommendationStrategy fallback;
    private final Duration timeout;

    public ResilientRecommendationStrategy(RecommendationStrategy primary, RecommendationStrategy fallback,
                                           Duration timeout) {
        this.primary = primary;
        this.fallback = fallback;
        this.timeout = timeout;
    }

    public ResilientRecommendationStrategy(RecommendationStrategy primary, RecommendationStrategy fallback) {
        this(primary, fallback, DEFAULT_TIMEOUT);
    }

    @Override
    public List<Dish> suggest(Order order) {
        List<Dish> suggestions = trySuggestWithPrimary(order);
        if (suggestions != null && !suggestions.isEmpty()) {
            return suggestions;
        }
        return suggestWithFallback(order);
    }

    // returns null when the primary strategy failed or did not answer in time
    private List<Dish> trySuggestWithPrimary(Order order) {
        // box to get the answer out of the thread (a lambda cannot assign a local variable)
        AtomicReference<List<Dish>> answer = new AtomicReference<>();

        Runnable askPrimary = () -> {
            try {
                answer.set(primary.suggest(order));
            } catch (RuntimeException e) {
                // the AI path failed: the answer stays null, the fallback will be used
            }
        };

        Thread thread = new Thread(askPrimary);
        thread.setDaemon(true); // a blocked AI call must never prevent the application from stopping
        thread.start();

        try {
            thread.join(timeout.toMillis()); // wait for the thread, at most "timeout"
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        if (thread.isAlive()) { // still running after the timeout: we stop waiting for it
            thread.interrupt();
            return null;
        }
        return answer.get();
    }

    private List<Dish> suggestWithFallback(Order order) {
        try {
            List<Dish> suggestions = fallback.suggest(order);
            return suggestions == null ? List.of() : suggestions;
        } catch (RuntimeException e) {
            return List.of();
        }
    }
}