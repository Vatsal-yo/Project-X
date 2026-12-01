package com.fooddispatch.repository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.fooddispatch.database.Database;
import com.fooddispatch.enums.OrderStatus;
import com.fooddispatch.model.Cart;
import com.fooddispatch.model.Customer;
import com.fooddispatch.model.Order;

public class OrderRepository {

    public long createOrder(Customer customer, Cart cart, BigDecimal total) throws SQLException {
        String orderSql = "INSERT INTO orders(customer_id,restaurant_id,total_amount,status) VALUES(?,?,?,?)";
        String itemSql = "INSERT INTO order_items(order_id,food_id,quantity,item_price) VALUES(?,?,?,?)";
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement op = c.prepareStatement(orderSql, Statement.RETURN_GENERATED_KEYS)) {
                validateCart(c, cart);
                op.setInt(1, customer.getId());
                op.setInt(2, cart.getRestaurantId());
                op.setBigDecimal(3, total);
                op.setString(4, OrderStatus.PLACED.name());
                op.executeUpdate();
                long id;
                try (ResultSet keys = op.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Order ID was not generated.");
                    
                    }id = keys.getLong(1);
                }
                try (PreparedStatement ip = c.prepareStatement(itemSql)) {
                    for (var e : cart.getItems().entrySet()) {
                        ip.setLong(1, id);
                        ip.setInt(2, e.getKey().getId());
                        ip.setInt(3, e.getValue());
                        ip.setBigDecimal(4, e.getKey().getPrice());
                        ip.addBatch();
                    }
                    ip.executeBatch();
                }
                try (PreparedStatement dp = c.prepareStatement("INSERT INTO deliveries(order_id,status) VALUES(?,?)")) {
                    dp.setLong(1, id);
                    dp.setString(2, "WAITING_FOR_KITCHEN");
                    dp.executeUpdate();
                }
                c.commit();
                return id;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    private void validateCart(Connection connection, Cart cart) throws SQLException {
        String restaurantSql = "SELECT restaurant_id FROM restaurants WHERE restaurant_id=? AND deleted_at IS NULL FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(restaurantSql)) {
            statement.setInt(1, cart.getRestaurantId());
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new SQLException("The restaurant is no longer available.");
                }
            }
        }
        String foodSql = """
            SELECT price FROM food_items WHERE food_id=? AND restaurant_id=?
            AND available=TRUE AND deleted_at IS NULL FOR UPDATE
            """;
        try (PreparedStatement statement = connection.prepareStatement(foodSql)) {
            for (var food : cart.getItems().keySet()) {
                statement.setInt(1, food.getId());
                statement.setInt(2, cart.getRestaurantId());
                try (ResultSet rows = statement.executeQuery()) {
                    if (!rows.next() || rows.getBigDecimal("price").compareTo(food.getPrice()) != 0) {
                        throw new SQLException("The menu changed. Please build your cart again.");
                    }
                }
            }
        }
    }

    public void updateStatus(long orderId, OrderStatus status) throws SQLException {
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement("UPDATE orders SET status=? WHERE order_id=?")) {
            p.setString(1, status.name());
            p.setLong(2, orderId);
            p.executeUpdate();
        }
        String deliveryStatus = status.name();
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement("UPDATE deliveries SET status=? WHERE order_id=?")) {
            p.setString(1, deliveryStatus);
            p.setLong(2, orderId);
            p.executeUpdate();
        }
    }

    public record Tracking(Order order, String partnerName) {}

    public Tracking findTracking(long orderId, int customerId) throws SQLException {
        String sql = """
            SELECT o.*, p.name AS partner_name
            FROM orders o LEFT JOIN deliveries d ON d.order_id=o.order_id
            LEFT JOIN delivery_partners p ON p.partner_id=d.partner_id
            WHERE o.order_id=? AND o.customer_id=?
            """;
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, orderId);
            statement.setInt(2, customerId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? new Tracking(map(rows), rows.getString("partner_name")) : null;
            }
        }
    }

    public Order findById(long id) throws SQLException {
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement("SELECT * FROM orders WHERE order_id=?")) {
            p.setLong(1, id);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? map(r) : null;
            }
        }
    }

    public List<Order> findByCustomer(int customerId) throws SQLException {
        return query("SELECT * FROM orders WHERE customer_id=? ORDER BY created_at DESC", customerId);
    }

    public List<Order> findAll() throws SQLException {
        return query("SELECT * FROM orders ORDER BY created_at DESC", null);
    }

    private List<Order> query(String sql, Integer customerId) throws SQLException {
        List<Order> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            if (customerId != null) {
                p.setInt(1, customerId);
            
            }try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    list.add(map(r));
            
                }}
        }
        return list;
    }

    private Order map(ResultSet r) throws SQLException {
        return new Order(r.getLong("order_id"), r.getInt("customer_id"), r.getInt("restaurant_id"), r.getBigDecimal("total_amount"), OrderStatus.valueOf(r.getString("status")), r.getTimestamp("created_at").toLocalDateTime());
    }

    public Map<String, BigDecimal> revenueByRestaurant() throws SQLException {
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        String sql = "SELECT r.name,r.restaurant_id,SUM(o.total_amount) revenue FROM orders o JOIN restaurants r ON o.restaurant_id=r.restaurant_id WHERE o.status='DELIVERED' GROUP BY r.restaurant_id,r.name ORDER BY revenue DESC";
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(sql); ResultSet r = p.executeQuery()) {
            while (r.next()) {
                map.put(r.getString("name") + " (#" + r.getInt("restaurant_id") + ")", r.getBigDecimal("revenue"));
        
            }}
        return map;
    }

    public Map<String, Integer> statusCounts() throws SQLException {
        Map<String, Integer> map = new TreeMap<>();
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement("SELECT status,COUNT(*) total FROM orders GROUP BY status"); ResultSet r = p.executeQuery()) {
            while (r.next()) {
                map.put(r.getString(1), r.getInt(2));
        
            }}
        return map;
    }
}
