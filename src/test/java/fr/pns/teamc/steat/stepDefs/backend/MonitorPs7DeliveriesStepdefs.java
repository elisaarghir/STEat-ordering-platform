package fr.pns.teamc.steat.stepDefs.backend;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.delivery.DeliveryEvent;
import fr.pns.teamc.steat.delivery.DeliveryEventListener;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.delivery.DeliveryStatus;
import fr.pns.teamc.steat.delivery.ps7.HttpDeliveryService;
import fr.pns.teamc.steat.delivery.ps7.Ps7Client;
import fr.pns.teamc.steat.delivery.ps7.Ps7Job;
import fr.pns.teamc.steat.monitoring.Alert;
import fr.pns.teamc.steat.monitoring.AlertType;
import fr.pns.teamc.steat.monitoring.DelayRule;
import fr.pns.teamc.steat.monitoring.DeliveryMonitor;
import fr.pns.teamc.steat.monitoring.FailureRateRule;
import fr.pns.teamc.steat.order.OrderInfos;
import fr.pns.teamc.steat.order.OrderSaver;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class MonitorPs7DeliveriesStepdefs {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 27);
    private static final LocalTime PROMISED = LocalTime.of(14, 0);

    private final Clock clock = Clock.fixed(TODAY.atTime(13, 30).atZone(PARIS).toInstant(), PARIS);
    private final Ps7Client ps7 = mock(Ps7Client.class);
    private final Map<String, Ps7Job> jobs = new HashMap<>();
    private final Map<String, DeliveryStatus> finalStatuses = new HashMap<>();
    private final List<Alert> alerts = new ArrayList<>();
    private HttpDeliveryService deliveryService;
    private FailureRateRule failureRateRule;
    private OrderSaver savedOrders = new OrderSaver();
    private String deliveryId;

    @Given("STEat follows the deliveries of PS7")
    public void steatFollowsTheDeliveriesOfPs7() {
        when(ps7.getOrder(anyString())).thenAnswer(call -> jobs.get(call.<String>getArgument(0)));
        startSteat();
    }

    private void startSteat() {
        deliveryService = new HttpDeliveryService(ps7, clock);
        failureRateRule = new FailureRateRule(clock);
        App.restoreFailureRate(failureRateRule, savedOrders);
        deliveryService.addDeliveryListener(new DeliveryMonitor(List.of(new DelayRule(clock), failureRateRule), alerts::add));
        deliveryService.addDeliveryListener(new DeliveryEventListener() {
            public void onDeliveryUpdate(DeliveryEvent event) {
                finalStatuses.put(event.infos().deliveryId(), event.status());
            }

            public void onDeliveryFailure(DeliveryEvent event) {
                finalStatuses.put(event.infos().deliveryId(), event.status());
            }
        });
    }

    private String startDelivery(LocalTime promisedTime) {
        String id = UUID.randomUUID().toString();
        DeliveryInfos infos = new DeliveryInfos(promisedTime, deliveryService.getDeliveryLocations().get(0), id);
        deliveryService.completeDelivery(infos);
        return id;
    }

    private String at(LocalTime time) {
        return TODAY.atTime(time).atZone(PARIS).toInstant().toString();
    }

    private void delivered(String id, LocalTime time) {
        jobs.put(id, new Ps7Job(id, Ps7Job.DELIVERED, "courier", "follow", at(PROMISED), at(time), null, null));
    }

    private void failed(String id, String reason) {
        jobs.put(id, new Ps7Job(id, Ps7Job.FAILED, "courier", "follow", at(PROMISED), null, reason, at(PROMISED)));
    }

    @Given("the delivery of Alice was promised for {word}")
    public void theDeliveryOfAliceWasPromisedFor(String time) {
        deliveryId = startDelivery(LocalTime.parse(time));
    }

    @When("PS7 reports that it was delivered at {word}")
    public void ps7ReportsThatItWasDeliveredAt(String time) {
        delivered(deliveryId, LocalTime.parse(time));
        deliveryService.pollOnce();
    }

    @Given("{int} deliveries were delivered and {int} failed")
    public void deliveriesWereDeliveredAndFailed(int delivered, int failed) {
        for (int i = 0; i < delivered; i++) {
            delivered(startDelivery(PROMISED), PROMISED);
        }
        for (int i = 0; i < failed; i++) {
            failed(startDelivery(PROMISED), "CLIENT_NOT_FOUND");
        }
        deliveryService.pollOnce();
        alerts.clear();
    }

    @When("PS7 reports that the courier could not find the client")
    public void ps7ReportsThatTheCourierCouldNotFindTheClient() {
        deliveryId = startDelivery(PROMISED);
        failed(deliveryId, "CLIENT_NOT_FOUND");
        deliveryService.pollOnce();
    }

    @Given("the saved orders contain {int} delivered and {int} failed deliveries")
    public void theSavedOrdersContainDeliveredAndFailedDeliveries(int delivered, int failed) {
        List<OrderInfos> orders = new ArrayList<>();
        for (int i = 0; i < delivered + failed; i++) {
            DeliveryStatus status = i < delivered ? DeliveryStatus.SUCCESS : DeliveryStatus.FAILED;
            DeliveryInfos infos = new DeliveryInfos(PROMISED, null, UUID.randomUUID().toString());
            orders.add(new OrderInfos(infos, List.of(), null, null, status));
        }
        savedOrders.restore(orders);
    }

    @When("STEat restarts")
    public void steatRestarts() {
        alerts.clear();
        startSteat();
    }

    @Then("the delivery ends with the status {string}")
    public void theDeliveryEndsWithTheStatus(String status) {
        assertEquals(DeliveryStatus.valueOf(status), finalStatuses.get(deliveryId));
    }

    @Then("the administrators are not alerted")
    public void theAdministratorsAreNotAlerted() {
        assertEquals(List.of(), alerts);
    }

    @Then("the administrators are alerted with a {string} of {int} for this delivery")
    public void theAdministratorsAreAlertedWithAOfForThisDelivery(String type, int value) {
        assertEquals(1, alerts.size());
        Alert alert = alerts.get(0);
        assertEquals(AlertType.valueOf(type), alert.type());
        assertEquals(value, alert.measuredValue(), 0.01);
        assertEquals(deliveryId, alert.deliveryId());
    }

    @Then("the failure rate is {int} percent")
    public void theFailureRateIsPercent(int rate) {
        assertEquals(rate, failureRateRule.rate(), 0.01);
        assertTrue(failureRateRule.isAboveThreshold());
    }
}
