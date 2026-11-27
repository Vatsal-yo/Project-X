package com.fooddispatch.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.fooddispatch.database.Database;
import com.fooddispatch.model.FoodItem;
import com.fooddispatch.model.Restaurant;

public class RestaurantRepository {

    public List<Restaurant> findAll() throws SQLException {
        List<Restaurant> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement("SELECT * FROM restaurants WHERE deleted_at IS NULL ORDER BY restaurant_id"); ResultSet r = p.executeQuery()) {
            while (r.next()) {
                list.add(new Restaurant(r.getInt("restaurant_id"), r.getString("name"), r.getString("location")));
        
            }}
        return list;
    }

    public List<FoodItem> findMenu(int restaurantId) throws SQLException {
        List<FoodItem> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement("SELECT f.* FROM food_items f JOIN restaurants r ON r.restaurant_id=f.restaurant_id WHERE f.restaurant_id=? AND f.available=TRUE AND f.deleted_at IS NULL AND r.deleted_at IS NULL ORDER BY f.food_id")) {
            p.setInt(1, restaurantId);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    list.add(new FoodItem(r.getInt("food_id"), restaurantId, r.getString("name"), r.getBigDecimal("price"), r.getBoolean("available")));
            
                }}
        }
        return list;
    }
}
