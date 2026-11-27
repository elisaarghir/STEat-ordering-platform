package fr.pns.teamc.steat.stepDefs.backend;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.app.Session;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.delivery.DeliveryEvent;
import fr.pns.teamc.steat.delivery.DeliveryEventListener;
import fr.pns.teamc.steat.delivery.DeliveryStatus;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.monitoring.Alert;
import fr.pns.teamc.steat.monitoring.AlertType;
import fr.pns.teamc.steat.monitoring.DelayRule;
import fr.pns.teamc.steat.monitoring.DeliveryMonitor;
import fr.pns.teamc.steat.monitoring.FailureRateRule;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.order.OrderInfos;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.payment.PaymentService;
import fr.pns.teamc.steat.user.UserManager;
import fr.pns.teamc.steat.user.UserProfile;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class OrderFlowStepdefs {

    UserProfile student;
    Restaurant restaurant;
    Random random;
    PaymentService paymentService;
    OrderController orderController;
    Session session;
    List<Alert> receivedAlerts = new ArrayList<>();
    List<DeliveryStatus> deliveryUpdates = new ArrayList<>();
    boolean alertSystemDown = false;

    @Given("the student {string} can order from {string}")
    public void theStudentCanOrderFrom(String name, String restaurantName) {
        student = new UserManager().factory().createUser(name, new Location("Caluire-et-Cuire", "Rue de l'Oratoire", 0, 45.784258, 4.840034));
        restaurant = new Restaurant(restaurantName, new Location("Caluire-et-Cuire", "Rue de Margnolles", 0, 45.787870, 4.843133));

        random = mock(Random.class);
        ExternalDeliveryService deliveryService = new ExternalDeliveryService(random);

        paymentService = mock(PaymentService.class);
        when(paymentService.requestPayment()).thenReturn(true);

        App app = mock(App.class);
        when(app.getDeliveryService()).thenReturn(deliveryService);
        when(app.getPaymentService()).thenReturn(paymentService);
        orderController = new OrderController(app);
        when(app.getOrderController()).thenReturn(orderController);
        session = new Session(app);

        DeliveryMonitor monitor = new DeliveryMonitor(List.of(new DelayRule(), new FailureRateRule()), alert -> {
            if (alertSystemDown) {
                throw new IllegalStateException("The alert system is down");
            }
            receivedAlerts.add(alert);
        });
        deliveryService.addDeliveryListener(monitor);
        deliveryService.addDeliveryListener(orderController.getOrderSaver());
        deliveryService.addDeliveryListener(new DeliveryEventListener() {
            public void onDeliveryUpdate(DeliveryEvent event) {
                deliveryUpdates.add(event.status());
            }

            public void onDeliveryFailure(DeliveryEvent event) {
                deliveryUpdates.add(event.status());
            }
        });
    }

    @Given("the payment of the student is refused")
    public void thePaymentOfTheStudentIsRefused() {
        when(paymentService.requestPayment()).thenReturn(false);
    }

    @Given("the alert system of the administrators is down")
    public void theAlertSystemOfTheAdministratorsIsDown() {
        alertSystemDown = true;
    }

    @When("the student orders {int} {string} delivered {int} minutes late")
    public void theStudentOrdersDeliveredMinutesLate(Integer amount, String dishName, Integer delay) {
        prepareDelivery(0.5, delay);
        order(amount, dishName);
    }

    @When("the student orders {int} {string} and the delivery is not completed")
    public void theStudentOrdersAndTheDeliveryIsNotCompleted(Integer amount, String dishName) {
        prepareDelivery(0.1, 0);
        order(amount, dishName);
    }

    @When("the student places {int} orders that are delivered")
    public void theStudentPlacesOrdersThatAreDelivered(Integer count) {
        prepareDelivery(0.5, 0);
        for (int i = 0; i < count; i++) {
            order(1, "Margherita");
        }
    }

    @When("the student places {int} orders that are not delivered")
    public void theStudentPlacesOrdersThatAreNotDelivered(Integer count) {
        prepareDelivery(0.1, 0);
        for (int i = 0; i < count; i++) {
            order(1, "Margherita");
        }
    }

    @When("the student tries to order {int} {string}")
    public void theStudentTriesToOrder(Integer amount, String dishName) {
        prepareDelivery(0.5, 0);
        order(amount, dishName);
    }

    @When("the student validates an empty order")
    public void theStudentValidatesAnEmptyOrder() {
        Order order = orderController.createOrder(student, restaurant);
        assertThrows(IllegalStateException.class, () -> OrderValidation.chooseDeliveryAndValidate(orderController, order));
        assertThrows(IllegalStateException.class, () -> orderController.processOrder(student, order));
    }

    private void prepareDelivery(double statusDraw, int delay) {
        when(random.nextDouble()).thenReturn(statusDraw);
        when(random.nextInt(anyInt())).thenAnswer(invocation -> Math.min(delay, (int) invocation.getArgument(0) - 1));
    }

    private void order(int amount, String dishName) {
        Order order = orderController.createOrder(student, restaurant);
        order.addDish(new Dish(dishName, 10, dishName + " description"), amount);
        OrderValidation.chooseDeliveryAndValidate(orderController, order);
        orderController.processOrder(student, order);
    }

    private OrderInfos orderOf(String dishName) {
        return orderController.getOrderSaver().getOrders(student)
                .filter(o -> o.kart().get(0).dish().name().equals(dishName))
                .findFirst()
                .orElseThrow();
    }

    @Then("the order of {string} is {string}")
    public void theOrderOfIs(String dishName, String status) {
        assertEquals(DeliveryStatus.valueOf(status), orderOf(dishName).deliveryStatus());
    }

    @Then("no alert is sent to the administrators")
    public void noAlertIsSentToTheAdministrators() {
        assertEquals(List.of(), receivedAlerts);
    }

    @Then("the administrators get a {string} alert of {int}")
    public void theAdministratorsGetAnAlertOf(String type, Integer value) {
        assertTrue(receivedAlerts.stream()
                .anyMatch(alert -> alert.type() == AlertType.valueOf(type) && alert.measuredValue() == value));
    }

    @Then("the student has {int} orders with the status {string}")
    public void theStudentHasOrdersWithTheStatus(Integer count, String status) {
        long orders = orderController.getOrderSaver().getOrders(student)
                .filter(o -> o.deliveryStatus() == DeliveryStatus.valueOf(status))
                .count();
        assertEquals(count.longValue(), orders);
    }

    @Then("the student has no order")
    public void theStudentHasNoOrder() {
        assertEquals(0, orderController.getOrderSaver().getOrders(student).count());
    }

    @Then("the delivery service sends no update")
    public void theDeliveryServiceSendsNoUpdate() {
        assertEquals(List.of(), deliveryUpdates);
    }

    @Then("the orders of {string} and {string} have different delivery references")
    public void theOrdersHaveDifferentDeliveryReferences(String firstDish, String secondDish) {
        assertNotEquals(orderOf(firstDish).deliveryInfos().deliveryId(), orderOf(secondDish).deliveryInfos().deliveryId());
    }

    @Then("the order history of the student shows {string} with the status {string}")
    public void theOrderHistoryOfTheStudentShows(String dishName, String status) {
        assertTrue(session.getPreviousOrders(student)
                .anyMatch(o -> o.kart().get(0).dish().name().equals(dishName)
                        && o.deliveryStatus() == DeliveryStatus.valueOf(status)));
    }

    @Then("no payment is requested")
    public void noPaymentIsRequested() {
        verify(paymentService, never()).requestPayment();
    }
}
