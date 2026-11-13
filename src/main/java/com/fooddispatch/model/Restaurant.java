package com.fooddispatch.model;

public class Restaurant {

    private final int id;
    private final String name;
    private final String location;

    public Restaurant(int id, String name, String location) {
        this.id = id;
        this.name = name;
        this.location = location;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getLocation() {
        return location;
    }

    @Override
    public String toString() {
        return id + " | " + name + " | " + location;
    }
}
