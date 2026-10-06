package fr.pns.teamc.steat.stepDefs.backend;

import fr.pns.teamc.steat.app.App;
import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.order.OrderController.Order;
import fr.pns.teamc.steat.order.OrderItem;
import fr.pns.teamc.steat.other.Location;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class AddDishesToCartStepdefs {

    CatalogService catalog = new CatalogService();
    Order order;

    @Given("a new order")
    public void aNewOrder() {
        order = App.createSession().order();
    }

    @Given("the restaurant {string} sells the dish {string} at {int} euros")
    public void theRestaurantSellsTheDish(String restaurantName, String dishName, Integer price) {
        boolean exists = catalog.getRestaurants().anyMatch(r -> r.getName().equals(restaurantName));
        if (!exists) {
            catalog.addRestaurant(new Restaurant(restaurantName, new Location("Biot", "Route des Colles", 930)));
        }
        catalog.addDish(restaurantName, new Dish(dishName, price, dishName + " description"));
    }

    Exception exception;

    @When("the user adds {int} {string} from the restaurant {string} to the cart")
    public void theUserAddsTheDishToTheCart(Integer amount, String dishName, String restaurantName) {
        try {
            Dish dish = catalog.getRestaurant(restaurantName).getDish(dishName);
            order.addDish(dish, amount);
        } catch (IllegalArgumentException e) {
            exception = e;
        }
    }

    @Then("the cart contains {int} {string}")
    public void theCartContains(Integer amount, String dishName) {
        OrderItem item = order.getOrderItems().stream()
                .filter(i -> i.dish().name().equals(dishName))
                .findFirst()
                .orElseThrow();
        assertEquals(amount.intValue(), item.amount());
    }

    @Then("the cart contains {int} different dish(es)")
    public void theCartContainsDifferentDishes(Integer count) {
        assertEquals(count.intValue(), order.getOrderItems().size());
    }

    @Then("an error is raised with the message {string}")
    public void anErrorIsRaisedWithTheMessage(String message) {
        assertEquals(message, exception.getMessage());
    }
}
