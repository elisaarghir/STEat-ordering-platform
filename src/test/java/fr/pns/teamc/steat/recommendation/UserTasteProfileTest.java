package fr.pns.teamc.steat.recommendation;

import fr.pns.teamc.steat.catalog.Dish;
import fr.pns.teamc.steat.catalog.DishCategory;
import fr.pns.teamc.steat.catalog.Restaurant;
import fr.pns.teamc.steat.delivery.DeliveryInfos;
import fr.pns.teamc.steat.order.Order;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.other.Location;
import fr.pns.teamc.steat.user.UserManager;
import fr.pns.teamc.steat.user.UserProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UserTasteProfileTest {

    private OrderController orderController;
    private UserProfile alice;
    private UserProfile bob;
    private Restaurant restaurant;
    private final Dish pizza = new Dish("Pizza", 10, "pizza", DishCategory.MAIN);
    private final Dish cola = new Dish("Cola", 2, "drink", DishCategory.DRINK);
    private final Dish tiramisu = new Dish("Tiramisu", 6, "dessert", DishCategory.DESSERT);
    private UserTasteProfileProvider provider;

    @BeforeEach
    void setUp() {
        orderController = new OrderController(null);
        UserManager userManager = new UserManager();
        alice = userManager.factory().createUser("TasteAlice", new Location("Biot", "Route", 1));
        bob = userManager.factory().createUser("TasteBob", new Location("Nice", "Valrose", 2));
        restaurant = new Restaurant("PolyPizza", new Location("Biot", "Route", 1));
        restaurant.addDish(pizza);
        restaurant.addDish(cola);
        restaurant.addDish(tiramisu);
        provider = new UserTasteProfileProvider(orderController.getOrderSaver());
    }

    private void save(UserProfile user, Dish... dishes) {
        Order order = orderController.createOrder(user, restaurant);
        for (Dish d : dishes) {
            order.addDish(d, 1);
        }
        DeliveryInfos infos = new DeliveryInfos(LocalTime.of(12, 0), user.location(), "D-past");
        orderController.getOrderSaver().saveOrder(order, infos, user);
    }

    @Test
    void userWithoutHistoryHasTheEmptyProfile() {
        assertTrue(provider.profileOf(alice).isEmpty());
        assertEquals(UserTasteProfile.EMPTY, provider.profileOf(alice));
    }

    @Test
    void unknownUserHasTheEmptyProfile() {
        assertTrue(provider.profileOf(null).isEmpty());
    }

    @Test
    void countsOrdersAndAveragesDishPrice() {
        save(alice, pizza, cola);
        save(alice, pizza);
        UserTasteProfile profile = provider.profileOf(alice);
        assertEquals(2, profile.orderCount());
        assertEquals(7, profile.averageDishPrice()); // (10 + 2 + 10) / 3 = 7.33
    }

    @Test
    void favoriteDishesAndCategoriesAreTheMostOrdered() {
        save(alice, pizza, cola);
        save(alice, pizza, tiramisu);
        save(alice, pizza, cola);
        UserTasteProfile profile = provider.profileOf(alice);
        assertEquals("Pizza", profile.favoriteDishes().get(0));
        assertEquals("Cola", profile.favoriteDishes().get(1));
        assertEquals(List.of(DishCategory.MAIN, DishCategory.DRINK), profile.favoriteCategories());
    }

    @Test
    void profileOnlyUsesTheOrdersOfThatUser() {
        save(alice, pizza);
        save(bob, tiramisu);
        assertEquals(List.of("Pizza"), provider.profileOf(alice).favoriteDishes());
        assertEquals(List.of("Tiramisu"), provider.profileOf(bob).favoriteDishes());
    }

    @Test
    void profileFromNullOrEmptyHistoryIsEmpty() {
        assertSame(UserTasteProfile.EMPTY, UserTasteProfile.from(null));
        assertSame(UserTasteProfile.EMPTY, UserTasteProfile.from(List.of()));
    }
}
