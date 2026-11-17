package com.fooddispatch.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fooddispatch.enums.OrderStatus;

public class Order {

    private final long id;
    private final int customerId;
    private final int restaurantId;
    private final BigDecimal total;
    private volatile OrderStatus status;
    private final LocalDateTime createdAt;

    public Order(long id, int customerId, int restaurantId, BigDecimal total, OrderStatus status, LocalDateTime createdAt) {
        this.id = id;
        this.customerId = customerId;
        this.restaurantId = restaurantId;
        this.total = total;
        this.status = status;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public int getCustomerId() {
        return customerId;
    }

    public int getRestaurantId() {
        return restaurantId;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return "Order #" + id + " | Rs. " + total + " | " + status + " | " + createdAt;
    }
}
