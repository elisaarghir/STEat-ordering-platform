package fr.pns.teamc.steat.catalog;

public record Dish(String name, int cost, String description, int preparationTime) {
    public Dish {
        if (preparationTime <= 0)
            throw new IllegalArgumentException("Preparation time must be strictly positive");
    }
}