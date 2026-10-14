package fr.pns.teamc.steat.stepDefs.backend;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.catalog.RestaurantInfos;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.order.OrderItem;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.user.UserManager;
import fr.pns.teamc.steat.user.UserProfile;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class AddDiscountStepdefs {
    private App app;
    private final CatalogService catalog = new CatalogService(false);
    private UserManager userManager;
    private OrderController orderController;
    private UserProfile userProfile;
    private UserProfile staffProfile;
    private Restaurant uncatalogedRestaurant;
    private Restaurant currentRestaurant;
    private Order order;
    private Exception exception;


    @Before
    public void setup(){
        app = Mockito.mock(App.class);
        userManager = new UserManager();
        Mockito.when(app.getUserManager()).thenReturn(userManager);
        orderController = new OrderController(app);
        userProfile = userManager.factory().createUser("Thomas", new Location("Nice", "foo", 1));

    }

    @Given("a restaurant named {string} in the catalog")
    public void aRestaurantNamedInTheCatalog(String restaurantName) {
        Restaurant restaurant = new Restaurant(restaurantName, new Location("Nice", "Boulevard Carnot", 23));
        catalog.addRestaurant(restaurant);
        currentRestaurant = restaurant;
        staffProfile = userManager.factory().createStaff("Owner", new Location("Nice", "foo", 1), RestaurantInfos.from(restaurant));
    }

    @Given("a restaurant named {string} not in the catalog")
    public void aRestaurantNamedNotInTheCatalog(String restaurantName) {
        uncatalogedRestaurant = new Restaurant(restaurantName, new Location("Nice", "Boulevard Carnot", 23));
        // Create staff for uncataloged restaurant (will fail when adding discount)
        staffProfile = userManager.factory().createStaff("Owner", new Location("Nice", "foo", 1), RestaurantInfos.from(uncatalogedRestaurant));
    }

    @Given("the restaurant {string} provides the dish {string} for {int} euros")
    public void theRestaurantProvidesTheDishForEuros(String restaurantName, String dishName, Integer price) {
        catalog.addDish(staffProfile, new Dish(dishName, price, dishName + " description"));
    }

    @When("the restaurant owner adds a discount of {int} percent to {string}")
    public void theRestaurantOwnerAddsADiscountOfPercentTo(Integer discount, String restaurantName) {
        try {
            catalog.addDiscount(staffProfile, discount);
        } catch (IllegalArgumentException e) {
            exception = e;
        }
    }

    @Then("the restaurant {string} has a discount of {int} percent")
    public void theRestaurantHasADiscountOfPercent(String restaurantName, Integer discount) {
        Restaurant restaurant = catalog.getRestaurant(restaurantName);
        assertEquals(discount.intValue(), restaurant.getDiscount());
    }

    @When("the user orders {int} {string} from {string}")
    public void theUserOrdersFrom(Integer amount, String dishName, String restaurantName) {
        Restaurant restaurant = catalog.getRestaurant(restaurantName);
        Dish dish = restaurant.getDish(dishName);
        order = orderController.createOrder(userProfile, restaurant);
        order.addDish(dish, amount);
    }

    @Then("the total price of the ordered item is {int} euros")
    public void theTotalPriceOfTheOrderedItemIsEuros(Integer expectedTotalPrice) {
        assertNotNull(order);
        OrderItem item = order.getOrderItems().getFirst();
        assertEquals(expectedTotalPrice.intValue(), item.getTotalPrice());
    }

    @Then("a discount error is raised with the message {string}")
    public void aDiscountErrorIsRaisedWithTheMessage(String message) {
        assertNotNull(exception);
        assertEquals(message, exception.getMessage());
    }
}
