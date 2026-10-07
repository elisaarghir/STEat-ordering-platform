package fr.pns.teamc.steat.payment;

import java.util.Random;

/**
 * Mock of the external payment service.
 * The answer is random: the payment is either accepted or refused.
 */
public class PaymentService {

    private final Random random = new Random();

    public boolean requestPayment() {
        return random.nextBoolean();
    }
}