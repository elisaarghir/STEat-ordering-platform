package fr.pns.teamc.steat.stepDefs.backend;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.delivery.DeliveryFailureStatus;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.DeliveryRequest;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.monitoring.delivery.BadDeliveryMonitor;
import fr.pns.teamc.steat.other.Location;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

public class BadDeliveryMonitoringStepdefs {

    /**
     * Replaces the randomness of ExternalDeliveryService so the outcome is deterministic:
     *  - nextDouble() = 0.0                     -> always below FAILURE_PROBABILITY, the delivery FAILS
     *  - nextInt(bound) with bound == number of
     *    DeliveryFailureStatus values           -> returns the forced failure status (once armed)
     *  - any other nextInt(bound)               -> 0 (first time slot, first location, no delay)
     *
     * It is only armed AFTER askForDelivery(), because that method also calls nextInt(4)
     * (there are 4 time slots, same as the number of failure statuses).
     */
    private static class ControlledRandom extends Random {
        private DeliveryFailureStatus forcedFailure;

        void forceFailure(DeliveryFailureStatus status) {
            this.forcedFailure = status;
        }

        @Override
        public double nextDouble() {
            return 0.0;
        }

        @Override
        public int nextInt(int bound) {
            if (forcedFailure != null && bound == DeliveryFailureStatus.values().length) {
                return forcedFailure.ordinal();
            }
            return 0;
        }
    }

    private final PrintStream originalOut = System.out;
    private final ByteArrayOutputStream capturedOut = new ByteArrayOutputStream();

    private App app; // deep stubs: app.getPaymentService() is a mock too, so askForRefund() can be verified
    private ControlledRandom random;
    private ExternalDeliveryService deliveryService;

    @Given("a bad delivery monitor")
    public void aBadDeliveryMonitor() {
        app = mock(App.class, RETURNS_DEEP_STUBS);
        random = new ControlledRandom();
        deliveryService = new ExternalDeliveryService(random);
        deliveryService.addBadDeliveryListener(new BadDeliveryMonitor(app));
    }

    @When("the delivery service reports a failed delivery with the status {string}")
    public void theDeliveryServiceReportsAFailedDelivery(String status) {
        DeliveryInfos infos = deliveryService.askForDelivery(new DeliveryRequest(new Location("Nice", "Avenue Valrose", 28), new Location("Biot", "Route des Colles", 930), LocalTime.of(12, 0), "Student"));
        random.forceFailure(DeliveryFailureStatus.valueOf(status));

        System.setOut(new PrintStream(capturedOut));
        deliveryService.completeDelivery(infos);
        System.setOut(originalOut);
    }

    @Then("the student is told {string}")
    public void theStudentIsTold(String message) {
        assertTrue(printedLines().contains(message),
                "Expected message \"" + message + "\" but got: " + printedLines());
    }

    @Then("the student is not told {string}")
    public void theStudentIsNotTold(String message) {
        assertFalse(printedLines().contains(message),
                "Unexpected message \"" + message + "\" in: " + printedLines());
    }

    @Then("a refund is requested")
    public void aRefundIsRequested() {
        verify(app.getPaymentService()).askForRefund();
    }

    @Then("no refund is requested")
    public void noRefundIsRequested() {
        verify(app.getPaymentService(), never()).askForRefund();
    }

    @After
    public void restoreStdout() {
        System.setOut(originalOut);
    }

    private List<String> printedLines() {
        return Arrays.stream(capturedOut.toString().split("\\R")).map(String::trim).toList();
    }
}