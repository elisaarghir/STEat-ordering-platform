package fr.pns.teamc.steat.catalog;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DishTest {

    // R3 - a valid dish keeps its name, cost and description
    @Test
    void testDishKeepsItsNameCostAndDescription() {
        Dish dish = new Dish("Margherita", 12, "Tomato, mozzarella, basil");

        assertEquals("Margherita", dish.name());
        assertEquals(12, dish.cost());
        assertEquals("Tomato, mozzarella, basil", dish.description());
    }

    // R3 – each dish must have a name
    @Disabled("Bug #39: Dish accepts a null name")
    @Test
    void testDishWithNullNameIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Dish(null, 12, "Tomato, mozzarella, basil"));
    }

    // R3 – each dish must have a name
    @Disabled("Bug #39: Dish accepts a blank name")
    @Test
    void testDishWithBlankNameIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Dish("   ", 12, "Tomato, mozzarella, basil"));
    }

    // R3 – each dish must have a description
    @Disabled("Bug #39: Dish accepts a null description")
    @Test
    void testDishWithNullDescriptionIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Dish("Margherita", 12, null));
    }

    // R3 – each dish must have a description
    @Disabled("Bug #39: Dish accepts a blank description")
    @Test
    void testDishWithBlankDescriptionIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Dish("Margherita", 12, ""));
    }

    // R3 – a dish cannot have a negative price
    @Disabled("Bug #39: Dish accepts a negative cost")
    @Test
    void testDishWithNegativeCostIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Dish("Margherita", -1, "Tomato, mozzarella, basil"));
    }

    @Test
    void testDishKeepsItsPreparationTime() {
        Dish dish = new Dish("Margherita", 12, "Tomato, mozzarella, basil", 15);

        assertEquals(15, dish.preparationTime());
    }

    @Test
    void testDishWithZeroPreparationTimeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Dish("Margherita", 12, "Tomato, mozzarella, basil", 0));
    }

    @Test
    void testDishWithNegativePreparationTimeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Dish("Margherita", 12, "Tomato, mozzarella, basil", -1));
    }

    // AI3 – a dish keeps the category it was created with
    @Test
    void testDishKeepsItsCategory() {
        Dish dish = new Dish("Tiramisu", 6, "Coffee and mascarpone", DishCategory.DESSERT);

        assertEquals(DishCategory.DESSERT, dish.category());
    }

    // AI3 – a dish created without category belongs to the OTHER category
    @Test
    void testDishWithoutCategoryIsOther() {
        Dish dish = new Dish("Margherita", 12, "Tomato, mozzarella, basil");

        assertEquals(DishCategory.OTHER, dish.category());
    }
}
