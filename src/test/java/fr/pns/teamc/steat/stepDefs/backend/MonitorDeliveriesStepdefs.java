package fr.pns.teamc.steat.stepDefs.backend;

import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.monitoring.Alert;
import fr.pns.teamc.steat.monitoring.AlertType;
import fr.pns.teamc.steat.monitoring.DelayRule;
import fr.pns.teamc.steat.monitoring.DeliveryMonitor;
import fr.pns.teamc.steat.monitoring.FailureRateRule;
import fr.pns.teamc.steat.other.Location;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class MonitorDeliveriesStepdefs {

    Random random;
    ExternalDeliveryService deliveryService;
    List<Alert> receivedAlerts = new ArrayList<>();
    DeliveryInfos infos = new DeliveryInfos(LocalTime.of(12, 0), new Location("Biot", "Route des Colles", 930), "D1");

    @Given("the delivery monitor follows the delivery service")
    public void theDeliveryMonitorFollowsTheDeliveryService() {
        random = mock(Random.class);
        deliveryService = new ExternalDeliveryService(random);
        DeliveryMonitor monitor = new DeliveryMonitor(List.of(new DelayRule(), new FailureRateRule()), receivedAlerts::add);
        deliveryService.addDeliveryListener(monitor);
    }

    @When("a delivery arrives {int} minutes after the agreed time")
    public void aDeliveryArrivesMinutesAfterTheAgreedTime(Integer delay) {
        when(random.nextDouble()).thenReturn(0.5);
        when(random.nextInt(anyInt())).thenReturn(delay);
        deliveryService.completeDelivery(infos);
    }

    @When("{int} deliveries succeed")
    public void deliveriesSucceed(Integer count) {
        when(random.nextDouble()).thenReturn(0.5);
        when(random.nextInt(anyInt())).thenReturn(0);
        for (int i = 0; i < count; i++) {
            deliveryService.completeDelivery(infos);
        }
    }

    @When("{int} deliveries fail")
    public void deliveriesFail(Integer count) {
        when(random.nextDouble()).thenReturn(0.1);
        when(random.nextInt(anyInt())).thenReturn(0);
        for (int i = 0; i < count; i++) {
            deliveryService.completeDelivery(infos);
        }
    }

    @Then("the administrators receive no alert")
    public void theAdministratorsReceiveNoAlert() {
        assertEquals(List.of(), receivedAlerts);
    }

    @Then("the administrators receive a {string} alert with the value {int}")
    public void theAdministratorsReceiveAnAlertWithTheValue(String type, Integer value) {
        assertTrue(receivedAlerts.stream()
                .anyMatch(alert -> alert.type() == AlertType.valueOf(type) && alert.measuredValue() == value));
    }

    @Then("the administrators receive {int} {string} alert")
    public void theAdministratorsReceiveAlerts(Integer count, String type) {
        assertEquals(count.longValue(), receivedAlerts.stream()
                .filter(alert -> alert.type() == AlertType.valueOf(type))
                .count());
    }
}
