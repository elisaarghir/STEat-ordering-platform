package fr.pns.teamc.steat.catalog;

public record Dish(String name, int cost, String description, DishCategory category) {

    public Dish(String name, int cost, String description) {
        this(name, cost, description, DishCategory.OTHER);
    }
}

