package fr.pns.teamc.steat.payment;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExternalPaymentServiceTest {

    @Test
    void testPaymentAccepted() {
        Random random = mock(Random.class);
        when(random.nextBoolean()).thenReturn(true);
        PaymentService paymentService = new ExternalPaymentService(random);

        assertTrue(paymentService.requestPayment());
        verify(random).nextBoolean();
    }

    @Test
    void testPaymentRefused() {
        Random random = mock(Random.class);
        when(random.nextBoolean()).thenReturn(false);
        PaymentService paymentService = new ExternalPaymentService(random);

        assertFalse(paymentService.requestPayment());
        verify(random).nextBoolean();
    }

    @Test
    void testPaymentAlwaysAccepted() {
        Random random = mock(Random.class);
        PaymentService paymentService = new ExternalPaymentService(random, true);

        assertTrue(paymentService.requestPayment());
        assertTrue(paymentService.requestPayment());
        verify(random, never()).nextBoolean();
    }

    @Test
    void testRefundStaysRandomWhenPaymentsAreAlwaysAccepted() {
        Random random = mock(Random.class);
        when(random.nextBoolean()).thenReturn(false);
        PaymentService paymentService = new ExternalPaymentService(random, true);

        assertFalse(paymentService.askForRefund());
    }

    @Test
    void testDefaultConstructor() {
        PaymentService paymentService = new ExternalPaymentService();

        assertDoesNotThrow(paymentService::requestPayment);
    }
}
