package fr.pns.teamc.steat.stepDefs.backend;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.catalog.RestaurantType;
import fr.pns.teamc.steat.delivery.DeliveryEvent;
import fr.pns.teamc.steat.delivery.DeliveryEventListener;
import fr.pns.teamc.steat.delivery.DeliveryStatus;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class TrackOrderDeliveryStepdefs {

    UserProfile user;
    Random random;
    PaymentService paymentService;
    OrderController orderController;
    List<DeliveryStatus> reportedStatuses = new ArrayList<>();
    Restaurant restaurant;

    @Given("a registered user {string}")
    public void aRegisteredUser(String name) {
        user = new UserManager().factory().createUser(name, new Location("Caluire-et-Cuire", "Rue de l'Oratoire", 0, 45.784258, 4.840034));
        restaurant = new Restaurant("Test Restaurant", RestaurantType.RESTAURANT, new Location("Nice", "foo", 1));

        random = mock(Random.class);
        when(random.nextInt(anyInt())).thenReturn(0);
        ExternalDeliveryService deliveryService = new ExternalDeliveryService(random);

        paymentService = mock(PaymentService.class);
        when(paymentService.requestPayment()).thenReturn(true);

        App app = mock(App.class);
        when(app.getDeliveryService()).thenReturn(deliveryService);
        when(app.getPaymentService()).thenReturn(paymentService);

        orderController = new OrderController(app);
        deliveryService.addDeliveryListener(orderController.getOrderSaver());
        deliveryService.addDeliveryListener(new DeliveryEventListener() {
            public void onDeliveryUpdate(DeliveryEvent event) {
                reportedStatuses.add(event.status());
            }

            public void onDeliveryFailure(DeliveryEvent event) {
                reportedStatuses.add(event.status());
            }
        });
    }

    @Given("the payment is refused")
    public void thePaymentIsRefused() {
        when(paymentService.requestPayment()).thenReturn(false);
    }

    @When("the (same )user orders {int} {string} and the delivery succeeds")
    public void theUserOrdersAndTheDeliverySucceeds(Integer amount, String dishName) {
        when(random.nextDouble()).thenReturn(0.5);
        order(amount, dishName);
    }

    @When("the (same )user orders {int} {string} and the delivery fails")
    public void theUserOrdersAndTheDeliveryFails(Integer amount, String dishName) {
        when(random.nextDouble()).thenReturn(0.1);
        order(amount, dishName);
    }

    @When("the user orders {int} {string}")
    public void theUserOrders(Integer amount, String dishName) {
        order(amount, dishName);
    }

    private void order(int amount, String dishName) {
        Order order = orderController.createOrder(user, restaurant);
        order.addDish(new Dish(dishName, 12, dishName + " description"), amount);
        OrderValidation.chooseDeliveryAndValidate(orderController, order);
        orderController.processOrder(user, order);
    }

    @Then("the order of {string} has the delivery status {string}")
    public void theOrderHasTheDeliveryStatus(String dishName, String status) {
        OrderInfos orderInfos = orderController.getOrderSaver().getOrders(user)
                .filter(o -> o.kart().get(0).dish().name().equals(dishName))
                .findFirst()
                .orElseThrow();
        assertEquals(DeliveryStatus.valueOf(status), orderInfos.deliveryStatus());
    }

    @Then("the delivery service reported {string} then {string}")
    public void theDeliveryServiceReported(String first, String second) {
        assertEquals(List.of(DeliveryStatus.valueOf(first), DeliveryStatus.valueOf(second)), reportedStatuses);
    }

    @Then("no delivery is started for the order")
    public void noDeliveryIsStartedForTheOrder() {
        assertEquals(List.of(), reportedStatuses);
    }

    @Then("the user has {int} order(s)")
    public void theUserHasOrders(Integer count) {
        assertEquals(count.longValue(), orderController.getOrderSaver().getOrders(user).count());
    }
}
