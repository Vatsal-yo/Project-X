package com.fooddispatch.service;

import java.sql.SQLException;

import com.fooddispatch.concurrency.WorkQueue;
import com.fooddispatch.model.Cart;
import com.fooddispatch.model.Customer;
import com.fooddispatch.repository.OrderRepository;

public class OrderService {

    private final OrderRepository orders;
    private final WorkQueue<Long> kitchenQueue;

    public OrderService(OrderRepository orders, WorkQueue<Long> kitchenQueue) {
        this.orders = orders;
        this.kitchenQueue = kitchenQueue;
    }

    public long placeOrder(Customer customer, Cart cart) throws SQLException {
        if (customer == null) {
            throw new IllegalArgumentException("Please select a customer first.");
        }
        if (cart == null || cart.isEmpty()) {
            throw new IllegalArgumentException("Your cart is empty.");
        }
        long id = orders.createOrder(customer, cart, cart.getTotal());
        kitchenQueue.put(id);
        return id;
    }
}
