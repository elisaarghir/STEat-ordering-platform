package fr.pns.teamc.steat.stepDefs.backend;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.capacityPolicy.FixedSlotCapacityPolicy;
import fr.pns.teamc.steat.capacityPolicy.OpeningHours;
import fr.pns.teamc.steat.capacityPolicy.TimeSlot;
import fr.pns.teamc.steat.capacityPolicy.WorkloadCapacityPolicy;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.catalog.RestaurantType;
import fr.pns.teamc.steat.delivery.DeliveryService;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.payment.PaymentService;
import fr.pns.teamc.steat.user.UserProfile;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class RestaurantCapacityPoliciesStepdefs {

    private final LocalDate monday = LocalDate.of(2026, 10, 12);
    private final Map<String, Restaurant> restaurants = new HashMap<>();
    private final Map<String, Map<TimeSlot, Integer>> fixedCapacities = new HashMap<>();
    private Order order;
    private LocalDateTime preparationTime;
    private RuntimeException capacityException;

    @Given("a restaurant named {string}")
    public void aRestaurantNamed(String restaurantName) {
        restaurants.put(restaurantName, new Restaurant(restaurantName, RestaurantType.RESTAURANT, new Location("Biot", "Route des Colles", 930)));
    }

    @Given("{string} is open on Monday from {string} to {string} with {int} cook(s)")
    public void restaurantIsOpenOnMonday(String restaurantName, String openingTime, String closingTime, int numberOfCooks) {
        restaurant(restaurantName).setOpeningHours(DayOfWeek.MONDAY, List.of(openingHours(openingTime, closingTime, numberOfCooks)));
    }

    @Given("{string} is also open on Monday from {string} to {string} with {int} cook(s)")
    public void restaurantIsAlsoOpenOnMonday(String restaurantName, String openingTime, String closingTime, int numberOfCooks) {
        Restaurant restaurant = restaurant(restaurantName);
        List<OpeningHours> mondayHours = new ArrayList<>(restaurant.getOpeningSchedule().getOpeningHours(DayOfWeek.MONDAY));
        mondayHours.add(openingHours(openingTime, closingTime, numberOfCooks));
        restaurant.setOpeningHours(DayOfWeek.MONDAY, mondayHours);
    }

    @Given("{string} has the following fixed-capacity slots:")
    public void restaurantHasFixedCapacitySlots(String restaurantName, DataTable dataTable) {
        Map<TimeSlot, Integer> capacities = new LinkedHashMap<>();
        for (Map<String, String> row : dataTable.asMaps()) capacities.put(timeSlot(row.get("start"), row.get("end")), Integer.parseInt(row.get("capacity")));
        fixedCapacities.put(restaurantName, capacities);
    }

    @When("the manager of {string} selects the fixed-slot capacity policy")
    public void managerSelectsFixedSlotPolicy(String restaurantName) {
        restaurant(restaurantName).setCapacityPolicy(new FixedSlotCapacityPolicy(configuredFixedCapacities(restaurantName)));
    }

    @Given("{string} uses its configured fixed-slot capacity policy")
    public void restaurantUsesFixedSlotPolicy(String restaurantName) {
        managerSelectsFixedSlotPolicy(restaurantName);
    }

    @Given("{string} uses the workload capacity policy")
    @When("the manager of {string} selects the workload capacity policy")
    public void restaurantUsesWorkloadPolicy(String restaurantName) {
        restaurant(restaurantName).setCapacityPolicy(new WorkloadCapacityPolicy());
    }

    @Then("the capacity policy of {string} is fixed-slot")
    public void capacityPolicyIsFixedSlot(String restaurantName) {
        assertInstanceOf(FixedSlotCapacityPolicy.class, restaurant(restaurantName).getCapacityPolicy());
    }

    @Then("the capacity policy of {string} is workload")
    public void capacityPolicyIsWorkload(String restaurantName) {
        assertInstanceOf(WorkloadCapacityPolicy.class, restaurant(restaurantName).getCapacityPolicy());
    }

    @Given("an order for {string} contains {int} {string} dish(es) requiring {int} minutes each")
    public void orderContainsDishes(String restaurantName, int amount, String dishName, int preparationDuration) {
        order = new Order(restaurant(restaurantName));
        order.addDish(new Dish(dishName, 12, dishName + " description", preparationDuration), amount);
    }

    @Given("{string} already has {int} dishes scheduled in the fixed slot from {string} to {string}")
    public void restaurantAlreadyHasDishesInFixedSlot(String restaurantName, int amount, String startTime, String endTime) {
        Restaurant restaurant = restaurant(restaurantName);
        Order existingOrder = new Order(restaurant);
        existingOrder.addDish(new Dish("Existing dish", 10, "Existing dish description", 10), amount);
        restaurant.addOrderToFixedSlot(timeSlot(startTime, endTime), existingOrder);
    }

    @Given("preparation line {int} of {string} is occupied from {string} to {string}")
    public void preparationLineIsOccupied(int lineNumber, String restaurantName, String startTime, String endTime) {
        Restaurant restaurant = restaurant(restaurantName);
        TimeSlot occupiedSlot = timeSlot(startTime, endTime);
        int duration = (int) Duration.between(occupiedSlot.startTime(), occupiedSlot.endTime()).toMinutes();
        Order existingOrder = new Order(restaurant);
        existingOrder.addDish(new Dish("Existing dish " + lineNumber, 10, "Existing dish description", duration), 1);
        restaurant.addPreparation(lineNumber - 1, occupiedSlot, existingOrder.getOrderItems().getFirst());
    }

    @When("the preparation time is requested at {string}")
    public void preparationTimeIsRequested(String evaluationTime) {
        preparationTime = null;
        capacityException = null;
        try {
            preparationTime = order.getRestaurant().getPreparationTime(order, dateTime(evaluationTime));
        } catch (RuntimeException exception) {
            capacityException = exception;
        }
    }

    @When("the preparation is reserved at {string}")
    public void preparationIsReserved(String evaluationTime) {
        preparationTime = order.getRestaurant().reservePreparation(order, dateTime(evaluationTime));
    }

    @When("the order is processed at {string} with an accepted payment")
    public void orderIsProcessedWithAcceptedPayment(String evaluationTime) {
        processOrder(evaluationTime, true);
    }

    @When("the order is processed at {string} with a refused payment")
    public void orderIsProcessedWithRefusedPayment(String evaluationTime) {
        processOrder(evaluationTime, false);
    }

    @Then("the preparation time is {string}")
    public void preparationTimeIs(String expectedTime) {
        assertNotNull(preparationTime);
        assertEquals(dateTime(expectedTime), preparationTime);
    }

    @Then("the preparation time stored in the order is {string}")
    public void storedPreparationTimeIs(String expectedTime) {
        assertEquals(dateTime(expectedTime), order.getPreparationTime());
    }

    @Then("the order has no stored preparation time")
    public void orderHasNoStoredPreparationTime() {
        assertNull(order.getPreparationTime());
    }

    @Then("the preparation schedule of {string} is empty")
    public void preparationScheduleIsEmpty(String restaurantName) {
        assertTrue(restaurant(restaurantName).getPreparationSchedule().isEmpty());
    }

    @Then("preparation line {int} of {string} contains {int} dish(es) from the order")
    public void preparationLineContainsDishes(int lineNumber, String restaurantName, int expectedAmount) {
        long scheduledDishes = restaurant(restaurantName).getPreparationSchedule().getCookSchedule(lineNumber - 1).values().stream().filter(item -> item.order() == order).count();
        assertEquals(expectedAmount, scheduledDishes);
    }

    @Then("each of the {int} preparation lines contains {int} dish(es) from the order")
    public void eachPreparationLineContainsDishes(int numberOfLines, int expectedAmount) {
        for (int lineNumber = 1; lineNumber <= numberOfLines; lineNumber++) preparationLineContainsDishes(lineNumber, order.getRestaurant().getName(), expectedAmount);
    }

    @Then("no preparation time is returned")
    public void noPreparationTimeIsReturned() {
        assertNull(preparationTime);
        assertNotNull(capacityException);
        assertInstanceOf(IllegalStateException.class, capacityException);
    }

    private void processOrder(String evaluationTime, boolean paymentAccepted) {
        App app = mock(App.class);
        DeliveryService deliveryService = mock(DeliveryService.class);
        PaymentService paymentService = mock(PaymentService.class);
        UserProfile userProfile = mock(UserProfile.class);
        when(userProfile.name()).thenReturn("Student");
        when(deliveryService.getAvailableSlots(any(), any(), any())).thenReturn(List.of(LocalTime.of(23, 0)));
        when(deliveryService.getDeliveryLocations()).thenReturn(List.of(new Location("Biot", "Route des Colles", 930)));
        when(app.getDeliveryService()).thenReturn(deliveryService);
        when(app.getPaymentService()).thenReturn(paymentService);
        when(paymentService.requestPayment()).thenReturn(paymentAccepted);
        OrderController orderController = new OrderController(app);
        OrderValidation.chooseDeliveryAndValidate(orderController, order, dateTime(evaluationTime));
        orderController.processOrder(userProfile, order, dateTime(evaluationTime));
    }

    private Restaurant restaurant(String restaurantName) {
        Restaurant restaurant = restaurants.get(restaurantName);
        if (restaurant == null) throw new IllegalArgumentException("Unknown restaurant: " + restaurantName);
        return restaurant;
    }

    private Map<TimeSlot, Integer> configuredFixedCapacities(String restaurantName) {
        Map<TimeSlot, Integer> capacities = fixedCapacities.get(restaurantName);
        if (capacities == null) throw new IllegalStateException("No fixed slots configured for restaurant: " + restaurantName);
        return capacities;
    }

    private OpeningHours openingHours(String openingTime, String closingTime, int numberOfCooks) {
        return new OpeningHours(LocalTime.parse(openingTime), LocalTime.parse(closingTime), numberOfCooks);
    }

    private TimeSlot timeSlot(String startTime, String endTime) {
        return new TimeSlot(dateTime(startTime), dateTime(endTime));
    }

    private LocalDateTime dateTime(String time) {
        return monday.atTime(LocalTime.parse(time));
    }
}
