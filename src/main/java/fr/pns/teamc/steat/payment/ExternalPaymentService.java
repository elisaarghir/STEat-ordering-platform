package fr.pns.teamc.steat.payment;

import java.util.Random;

public class ExternalPaymentService implements PaymentService {

    private final Random random;
    public ExternalPaymentService(Random random) {
        this.random = random;
    }
    public ExternalPaymentService() {
        this(new Random());
    }
    public boolean requestPayment() {
        return random.nextBoolean();
    }
    public boolean askForRefund() {
        return random.nextBoolean();
    }
}
