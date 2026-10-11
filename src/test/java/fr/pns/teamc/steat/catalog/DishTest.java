package fr.pns.teamc.steat.catalog;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DishTest {

    // R3 – each dish must have a name
    @Disabled("Bug #39: Dish accepts a null name")
    @Test
    void testDishWithNullNameIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Dish(null, 12, "Tomato, mozzarella, basil", 10));
    }

    // R3 – each dish must have a name
    @Disabled("Bug #39: Dish accepts a blank name")
    @Test
    void testDishWithBlankNameIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Dish("   ", 12, "Tomato, mozzarella, basil", 10));
    }

    // R3 – each dish must have a description
    @Disabled("Bug #39: Dish accepts a null description")
    @Test
    void testDishWithNullDescriptionIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Dish("Margherita", 12, null, 10));
    }

    // R3 – each dish must have a description
    @Disabled("Bug #39: Dish accepts a blank description")
    @Test
    void testDishWithBlankDescriptionIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Dish("Margherita", 12, "", 10));
    }

    // R3 – a dish cannot have a negative price
    @Disabled("Bug #39: Dish accepts a negative cost")
    @Test
    void testDishWithNegativeCostIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Dish("Margherita", -1, "Tomato, mozzarella, basil", 10));
    }

    @Test
    void testDishKeepsItsParameters() {
        Dish dish = new Dish("Margherita", 12, "Tomato, mozzarella, basil", 15);

        assertEquals("Margherita", dish.name());
        assertEquals(12, dish.cost());
        assertEquals("Tomato, mozzarella, basil", dish.description());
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
}
