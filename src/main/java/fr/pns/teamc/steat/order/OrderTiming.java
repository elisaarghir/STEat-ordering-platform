package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.delivery.DeliveryStatus;
import java.time.Instant;

public record OrderTiming(Instant sentAt, Instant preparationStartedAt, Instant deliveryStartedAt,
                          Instant estimatedArrivalAt, Instant failedAt) {
    public DeliveryStatus statusAt(Instant now) {
        if (failedAt != null && !now.isBefore(failedAt)) return DeliveryStatus.FAILED;
        if (now.isBefore(preparationStartedAt)) return DeliveryStatus.PENDING;
        if (now.isBefore(deliveryStartedAt)) return DeliveryStatus.PREPARING;
        return now.isBefore(estimatedArrivalAt) ? DeliveryStatus.IN_PROGRESS : DeliveryStatus.SUCCESS;
    }
}
