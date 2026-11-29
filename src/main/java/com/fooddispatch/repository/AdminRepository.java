package com.fooddispatch.repository;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.fooddispatch.database.Database;

public class AdminRepository {
    public enum RecordType {
        RESTAURANT("restaurants", "restaurant_id", "location"),
        MENU_ITEM("food_items", "food_id", "price"),
        PARTNER("delivery_partners", "partner_id", "completed_deliveries");

        private final String table;
        private final String id;
        private final String detail;

        RecordType(String table, String id, String detail) {
            this.table = table;
            this.id = id;
            this.detail = detail;
        }
    }

    public List<String> list(RecordType type, boolean deleted) throws SQLException {
        String filter = deleted ? " IS NOT NULL" : " IS NULL";
        String columns = type.id + ", name, " + type.detail;
        if (type == RecordType.MENU_ITEM) {
            columns += ", restaurant_id";
        } else if (type == RecordType.PARTNER) {
            columns += ", available";
        }
        String sql = "SELECT " + columns + " FROM " + type.table
            + " WHERE deleted_at" + filter + " ORDER BY " + type.id;
        List<String> records = new ArrayList<>();
        try (var connection = Database.getConnection();
             var statement = connection.prepareStatement(sql);
             var rows = statement.executeQuery()) {
            while (rows.next()) {
                String detail = switch (type) {
                    case RESTAURANT -> rows.getString("location");
                    case MENU_ITEM -> "Restaurant #" + rows.getInt("restaurant_id")
                        + " | Rs. " + rows.getBigDecimal("price");
                    case PARTNER -> rows.getInt("completed_deliveries") + " deliveries"
                        + (deleted ? "" : rows.getBoolean("available") ? " | Available" : " | On delivery");
                };
                records.add("#" + rows.getInt(type.id) + " | " + rows.getString("name") + " | " + detail);
            }
        }
        return records;
    }

    public void addRestaurant(String name, String location) throws SQLException {
        execute("INSERT INTO restaurants(name, location) VALUES (?, ?)", name, location);
    }

    public boolean addMenuItem(int restaurantId, String name, BigDecimal price) throws SQLException {
        String sql = """
            INSERT INTO food_items(restaurant_id, name, price)
            SELECT restaurant_id, ?, ? FROM restaurants
            WHERE restaurant_id=? AND deleted_at IS NULL
            """;
        return execute(sql, name, price, restaurantId) == 1;
    }

    public void addPartner(String name) throws SQLException {
        execute("INSERT INTO delivery_partners(name) VALUES (?)", name);
    }

    public boolean editRestaurant(int id, String name, String location) throws SQLException {
        return execute("UPDATE restaurants SET name=?, location=? WHERE restaurant_id=? AND deleted_at IS NULL",
            name, location, id) == 1;
    }

    public boolean editMenuItem(int id, String name, BigDecimal price) throws SQLException {
        return execute("UPDATE food_items SET name=?, price=? WHERE food_id=? AND deleted_at IS NULL",
            name, price, id) == 1;
    }

    public boolean editPartner(int id, String name) throws SQLException {
        return execute("UPDATE delivery_partners SET name=? WHERE partner_id=? AND deleted_at IS NULL",
            name, id) == 1;
    }

    public boolean setDeleted(RecordType type, int id, boolean deleted) throws SQLException {
        String value = deleted ? "CURRENT_TIMESTAMP" : "NULL";
        String filter = deleted ? " IS NULL" : " IS NOT NULL";
        String sql = "UPDATE " + type.table + " SET deleted_at=" + value
            + " WHERE " + type.id + "=? AND deleted_at" + filter;
        return execute(sql, id) == 1;
    }

    private int execute(String sql, Object... parameters) throws SQLException {
        try (var connection = Database.getConnection();
             var statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) {
                statement.setObject(i + 1, parameters[i]);
            }
            return statement.executeUpdate();
        }
    }
}
