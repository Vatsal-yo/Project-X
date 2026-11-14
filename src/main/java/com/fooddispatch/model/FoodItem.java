package com.fooddispatch.model;

import java.math.BigDecimal;

public class FoodItem {

    private final int id;
    private final int restaurantId;
    private final String name;
    private final BigDecimal price;
    private final boolean available;

    public FoodItem(int id, int restaurantId, String name, BigDecimal price, boolean available) {
        this.id = id;
        this.restaurantId = restaurantId;
        this.name = name;
        this.price = price;
        this.available = available;
    }

    public int getId() {
        return id;
    }

    public int getRestaurantId() {
        return restaurantId;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public boolean isAvailable() {
        return available;
    }

    @Override
    public String toString() {
        return id + " | " + name + " | Rs. " + price + (available ? "" : " | UNAVAILABLE");
    }
}
