package fr.pns.teamc.steat.monitoring;

import fr.pns.teamc.steat.delivery.DeliveryEvent;
import fr.pns.teamc.steat.delivery.DeliveryStatus;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Deque;

public class FailureRateRule implements AlertRule {

    static final double THRESHOLD = 20.0;
    static final int WINDOW = 20;
    static final int MIN_DELIVERIES = 10;

    private final Deque<Boolean> history = new ArrayDeque<>();
    private final Clock clock;

    public FailureRateRule(Clock clock) {
        this.clock = clock;
    }

    public FailureRateRule() {
        this(Clock.systemDefaultZone());
    }

    public Alert evaluate(DeliveryEvent event) {
        history.addLast(event.status() == DeliveryStatus.FAILED);
        if (history.size() > WINDOW) {
            history.removeFirst();
        }
        if (history.size() < MIN_DELIVERIES) {
            return null;
        }
        int failures = 0;
        for (boolean failed : history) {
            if (failed) {
                failures++;
            }
        }
        double rate = failures * 100.0 / history.size();
        if (rate > THRESHOLD) {
            return new Alert(AlertType.FAILURE_RATE, rate, THRESHOLD, LocalDateTime.now(clock));
        }
        return null;
    }
}
