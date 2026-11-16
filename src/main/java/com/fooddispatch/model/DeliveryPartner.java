package com.fooddispatch.model;

public class DeliveryPartner {

    private final int id;
    private final String name;
    private final int completedDeliveries;

    public DeliveryPartner(int id, String name, int completedDeliveries) {
        this.id = id;
        this.name = name;
        this.completedDeliveries = completedDeliveries;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getCompletedDeliveries() {
        return completedDeliveries;
    }

    @Override
    public String toString() {
        return id + " | " + name + " | completed: " + completedDeliveries;
    }
}
