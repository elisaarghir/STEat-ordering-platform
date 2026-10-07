package fr.pns.teamc.steat.stepDefs.backend;

import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.order.OrderItem;
import fr.pns.teamc.steat.other.Location;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class AddDiscountStepdefs {

    private final CatalogService catalog = new CatalogService();
    private final OrderController orderController = new OrderController();
    private Restaurant uncatalogedRestaurant;
    private OrderController.Order order;
    private Exception exception;

    @Given("a restaurant named {string} in the catalog")
    public void aRestaurantNamedInTheCatalog(String restaurantName) {
        Restaurant restaurant = new Restaurant(restaurantName, new Location("Nice", "Boulevard Carnot", 23));
        catalog.addRestaurant(restaurant);
    }

    @Given("a restaurant named {string} not in the catalog")
    public void aRestaurantNamedNotInTheCatalog(String restaurantName) {
        uncatalogedRestaurant = new Restaurant(restaurantName, new Location("Nice", "Boulevard Carnot", 23));
    }

    @Given("the restaurant {string} provides the dish {string} for {int} euros")
    public void theRestaurantProvidesTheDishForEuros(String restaurantName, String dishName, Integer price) {
        catalog.addDish(restaurantName, new Dish(dishName, price, dishName + " description"));
    }

    @When("the restaurant owner adds a discount of {int} percent to {string}")
    public void theRestaurantOwnerAddsADiscountOfPercentTo(Integer discount, String restaurantName) {
        try {
            Restaurant restaurant;
            if (uncatalogedRestaurant != null && uncatalogedRestaurant.getName().equals(restaurantName)) {
                restaurant = uncatalogedRestaurant;
            } else {
                restaurant = catalog.getRestaurant(restaurantName);
            }
            catalog.addDiscount(restaurant, discount);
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
        order = orderController.createOrder();
        order.addDish(dish, amount, restaurant);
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
