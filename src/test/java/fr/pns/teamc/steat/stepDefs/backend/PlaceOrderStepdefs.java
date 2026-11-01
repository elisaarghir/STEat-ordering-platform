package fr.pns.teamc.steat.stepDefs.backend;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.app.Session;
import fr.pns.teamc.steat.capacityPolicy.CapacityPolicy;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.payment.PaymentService;
import fr.pns.teamc.steat.user.UserManager;
import fr.pns.teamc.steat.user.UserProfile;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class PlaceOrderStepdefs {

    static final LocalDateTime EVALUATION_TIME = LocalDateTime.of(2026, 11, 2, 11, 0);
    static final LocalDateTime READY_AT = LocalDateTime.of(2026, 11, 2, 12, 15);

    UserProfile student;
    Restaurant restaurant;
    PaymentService paymentService;
    OrderController orderController;
    Session session;
    Order order;
    List<LocalTime> availableTimes;
    RuntimeException refusal;

    @Given("the student {string} starts an order at {string}")
    public void theStudentStartsAnOrderAt(String name, String restaurantName) {
        student = new UserManager().factory().createUser(name, new Location("Biot", "Route des Colles", 930));
        restaurant = new Restaurant(restaurantName, new Location("Nice", "Avenue Valrose", 28));
        CapacityPolicy capacityPolicy = mock(CapacityPolicy.class);
        when(capacityPolicy.getPreparationTime(any(), eq(restaurant), any())).thenReturn(READY_AT);
        restaurant.setCapacityPolicy(capacityPolicy);

        paymentService = mock(PaymentService.class);
        when(paymentService.requestPayment()).thenReturn(true);

        App app = mock(App.class);
        when(app.getDeliveryService()).thenReturn(new ExternalDeliveryService(new Random(42)));
        when(app.getPaymentService()).thenReturn(paymentService);
        orderController = new OrderController(app);
        when(app.getOrderController()).thenReturn(orderController);
        session = new Session(app);

        order = session.order(student, restaurant);
    }

    @Given("the student adds {int} {string} to the order")
    public void theStudentAddsToTheOrder(int amount, String dishName) {
        order.addDish(new Dish(dishName, 12, "A pizza from " + restaurant.getName()), amount);
    }

    @Given("the student chooses the first available delivery time")
    public void theStudentChoosesTheFirstAvailableDeliveryTime() {
        List<LocalTime> times = orderController.getAvailableDeliveryTimes(order, EVALUATION_TIME);
        orderController.chooseDeliveryTime(order, times.get(0), EVALUATION_TIME);
    }

    @When("the student chooses the delivery time {string}")
    public void theStudentChoosesTheDeliveryTime(String time) {
        try {
            orderController.chooseDeliveryTime(order, LocalTime.parse(time), EVALUATION_TIME);
        } catch (RuntimeException e) {
            refusal = e;
        }
    }

    @When("the student chooses the delivery location {string}")
    public void theStudentChoosesTheDeliveryLocation(String road) {
        Location location = session.getDeliveryLocations().stream()
                .filter(l -> l.road().equals(road))
                .findFirst()
                .orElseThrow();
        try {
            session.chooseDeliveryLocation(order, location);
        } catch (RuntimeException e) {
            refusal = e;
        }
    }

    @When("the student validates the order")
    public void theStudentValidatesTheOrder() {
        session.validateOrder(order);
    }

    @When("the student asks for the available delivery times")
    public void theStudentAsksForTheAvailableDeliveryTimes() {
        availableTimes = orderController.getAvailableDeliveryTimes(order, EVALUATION_TIME);
    }

    @Then("every delivery time is after the preparation time of the order")
    public void everyDeliveryTimeIsAfterThePreparationTimeOfTheOrder() {
        assertFalse(availableTimes.isEmpty());
        assertTrue(availableTimes.stream().allMatch(time -> time.isAfter(READY_AT.toLocalTime())));
    }

    @Then("the order is refused with the message {string}")
    public void theOrderIsRefusedWithTheMessage(String message) {
        assertNotNull(refusal);
        assertEquals(message, refusal.getMessage());
    }
}
