package fr.pns.teamc.steat.order;

import fr.pns.teamc.steat.catalog.Dish;

public record OrderItem(Dish dish,int amount) {
}
