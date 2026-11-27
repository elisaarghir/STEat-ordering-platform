package fr.pns.teamc.steat.stepDefs.backend;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.app.Session;
import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.delivery.DeliveryFailureStatus;
import fr.pns.teamc.steat.delivery.DeliveryRequest;
import fr.pns.teamc.steat.delivery.DeliveryStatus;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.monitoring.delivery.BadDeliveryMonitor;
import fr.pns.teamc.steat.monitoring.delivery.ResolutionStatus;
import fr.pns.teamc.steat.order.OrderInfos;
import fr.pns.teamc.steat.payment.PaymentService;
import fr.pns.teamc.steat.user.UserManager;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.time.LocalTime;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

public class BadDeliveryMonitoringStepdefs {
    private final PaymentService paymentService = mock(PaymentService.class);
    private final ExternalDeliveryService deliveryService =
            new ExternalDeliveryService(new Random(), ExternalDeliveryService.ALL_DAY_SLOTS, true);
    private Session session;
    private OrderInfos order;

    @Given("a paid order out for delivery")
    public void aPaidOrderOutForDelivery() {
        var monitor = new BadDeliveryMonitor(paymentService);
        var app = mock(App.class);
        when(app.getBadDeliveryMonitor()).thenReturn(monitor);
        session = new Session(app);
        deliveryService.addBadDeliveryListener(monitor);

        var location = deliveryService.getDeliveryLocations().getFirst();
        var restaurant = new CatalogService(true).getRestaurant("Pasta Palace");
        var student = new UserManager(false).factory().createUser("Student", location);
        var request = new DeliveryRequest(restaurant.getLocation(), location, LocalTime.NOON, student.name());
        var delivery = deliveryService.askForDelivery(request);
        deliveryService.completeDelivery(delivery);
        order = new OrderInfos(delivery, List.of(), student, restaurant, DeliveryStatus.IN_PROGRESS);
    }

    @Given("the payment service {word} the refund")
    public void thePaymentServiceRespondsToTheRefund(String answer) {
        when(paymentService.askForRefund()).thenReturn(answer.equals("accepts"));
    }

    @When("the delivery service reports a failed delivery with the status {string}")
    public void theDeliveryServiceReportsAFailure(String reason) {
        deliveryService.reportDelivery(order.deliveryInfos().deliveryId(), DeliveryStatus.FAILED,
                null, DeliveryFailureStatus.valueOf(reason));
    }

    @When("the student cancels the delivery")
    public void theStudentCancelsTheDelivery() {
        session.cancelOrder(order);
    }

    @When("the student requests a refund")
    public void theStudentRequestsARefund() {
        session.requestRefund(order);
    }

    @Then("the incident resolution is {string}")
    public void theIncidentResolutionIs(String status) {
        assertEquals(ResolutionStatus.valueOf(status), session.getIncidentStatus(order).orElseThrow());
    }

    @Then("the payment service receives {int} refund requests")
    public void thePaymentServiceReceivesRefundRequests(int count) {
        verify(paymentService, times(count)).askForRefund();
    }
}
