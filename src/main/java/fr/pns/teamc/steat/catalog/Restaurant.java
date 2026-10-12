package fr.pns.teamc.steat.catalog;

import fr.pns.teamc.steat.other.Location;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

public class Restaurant {

    private final UUID id;
    private final String name;
    private final RestaurantType restaurantType;
    private final Location location;
    private final List<Dish> dishes = new ArrayList<>();
    private int discount = 0; // Discount percentage (e.g., 20 means 20% off)
    private LoyaltyDiscount loyaltyDiscount = new LoyaltyDiscount(0,10000);

    public Restaurant(String name, RestaurantType restaurantType, Location location) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.restaurantType = restaurantType;
        this.location = location;
    }

    public Restaurant(String name, Location location){
        this(name, RestaurantType.RESTAURANT, location);
    }

    public UUID getId() {
        return id;
    }

    public RestaurantType getRestaurantType(){
        return restaurantType;
    }

    public Location getLocation(){
        return location;
    }

    public int getDiscount() {
        return discount;
    }

    public void addDiscount(int amount){
        discount = amount;
    }

    public int getTotalDiscount(int nbPreviousOrder){
        if((nbPreviousOrder % loyaltyDiscount.nbPreviousOrder)==0 && nbPreviousOrder!=0){
            return this.discount+loyaltyDiscount.amount;
        }
        return discount;
    }

    public void addLoyaltyDiscount(int amount, int nbPreviousOrder){
        loyaltyDiscount = new LoyaltyDiscount(amount,nbPreviousOrder);
    }

    public Dish getDish(String dishName) {
        return dishes.stream()
                .filter(dish -> dish.name().equals(dishName))
                .findFirst()
                .orElse(null);
    }
    public String getName() {
        return name;
    }

    public Stream<Dish> getDishes(){
        return dishes.stream();
    }

    public void addDish(Dish dish) {
        dishes.add(dish);
    }

    public boolean removeDish(String dishName) {
        return dishes.removeIf(d -> d.name().equalsIgnoreCase(dishName));
    }

    private record LoyaltyDiscount(int amount,int nbPreviousOrder) {}


}
