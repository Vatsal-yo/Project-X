package com.fooddispatch.model;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public class Cart {

    private final int restaurantId;
    private final Map<FoodItem, Integer> items = new LinkedHashMap<>();

    public Cart(int restaurantId) {
        this.restaurantId = restaurantId;
    }

    public int getRestaurantId() {
        return restaurantId;
    }

    public void add(FoodItem item, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        
        }items.merge(item, quantity, Integer::sum);
    }

    public void remove(int foodId) {
        items.keySet().removeIf(item -> item.getId() == foodId);
    }

    public Map<FoodItem, Integer> getItems() {
        return items;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public BigDecimal getSubtotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (var entry : items.entrySet()) {
            total = total.add(entry.getKey().getPrice().multiply(BigDecimal.valueOf(entry.getValue())));
        
        }return total;
    }

    public BigDecimal getDeliveryFee() {
        return new BigDecimal("30.00");
    }

    public BigDecimal getTotal() {
        return getSubtotal().add(getDeliveryFee());
    }

    public String formatBill() {
        StringBuilder bill = new StringBuilder("\n========== BILL ==========\n");
        items.forEach((item, qty) -> bill.append(String.format("%-22s x %-3d Rs. %s%n", item.getName(), qty, item.getPrice().multiply(BigDecimal.valueOf(qty)))));
        return bill.append("Subtotal: Rs. ").append(getSubtotal()).append("\nDelivery: Rs. ").append(getDeliveryFee()).append("\nTOTAL: Rs. ").append(getTotal()).append("\n==========================").toString();
    }

    public void print() {
        if (items.isEmpty()) {
            System.out.println("Cart is empty.");
            return;
        }
        System.out.println(formatBill());
    }
}
