package fr.pns.teamc.steat.catalog;

import java.util.Objects;

public class Dish {

    private final String name;
    private final Integer cost;

    public Dish(String name, int cost) {
        this.name = name;
        this.cost = cost;
    }

    public String getName() {
        return name;
    }

    public Integer getCost() {
        return cost;
    }

    @Override
    public boolean equals(Object o){
        if (this==o) return true;
        if (!(o instanceof Dish dish)) return false;
        return Objects.equals(name, dish.name);
    }

    @Override
    public int hashCode(){
        return Objects.hash(name);
    }

}
