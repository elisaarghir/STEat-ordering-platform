package fr.pns.teamc.steat.stepDefs.backend;

import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.other.Location;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SeeAllDishesStepdefs {

    CatalogService catalog;
    List<Restaurant> consultedRestaurants;

    @Given("a catalog")
    public CatalogService aCatalog() {
        this.catalog = new CatalogService();
        return catalog;
    }

    @Given("the restaurant {string} offers the dish {string} at {int} euros")
    public void theRestaurantOffersTheDish(String restaurantName, String dishName, Integer price) {
        boolean exists = catalog.getRestaurants().anyMatch(r -> r.getName().equals(restaurantName));
        if (!exists) {
            catalog.addRestaurant(new Restaurant(restaurantName, new Location("Biot", "Route des Colles", 930)));
        }
        catalog.addDish(restaurantName, new Dish(dishName, price, dishName + " description"));
    }

    @When("the user consults all the dishes")
    public void theUserConsultsAllTheDishes() {
        consultedRestaurants = catalog.getRestaurants().toList();
    }

    @Then("the user sees the dish {string} from the restaurant {string} at {int} euros")
    public void theUserSeesTheDish(String dishName, String restaurantName, Integer price) {
        Restaurant restaurant = consultedRestaurants.stream()
                .filter(r -> r.getName().equals(restaurantName))
                .findFirst()
                .orElseThrow();
        assertTrue(restaurant.getDishes().anyMatch(dish -> dish.name().equals(dishName) && dish.cost() == price));
    }

    @Then("the user sees {int} dish(es)")
    public void theUserSeesDishes(Integer count) {
        long total = consultedRestaurants.stream().mapToLong(r -> r.getDishes().count()).sum();
        assertEquals(count.longValue(), total);
    }

    Exception exception;

    @When("the user looks for the dishes of the restaurant {string}")
    public void theUserLooksForTheDishesOfTheRestaurant(String restaurantName) {
        try {
            catalog.getRestaurant(restaurantName).getDishes();
        } catch (IllegalArgumentException e) {
            exception = e;
        }
    }

    @Then("an exception is raised with the message {string}")
    public void anExceptionIsRaisedWithTheMessage(String message) {
        assertEquals(message, exception.getMessage());
    }

    @Then("the catalog contains between {int} and {int} restaurants")
    public void catalogContainsRestaurants(int minimum, int maximum) {
        long count = catalog.getRestaurants().count();

        assertTrue(count >= minimum);
        assertTrue(count <= maximum);
    }

    @Then("every restaurant contains between {int} and {int} dishes")
    public void everyRestaurantContainsDishes(int minimum, int maximum) {
        catalog.getRestaurants().forEach(restaurant -> {
            long count = restaurant.getDishes().count();

            assertTrue(count >= minimum);
            assertTrue(count <= maximum);
        });
    }
}
