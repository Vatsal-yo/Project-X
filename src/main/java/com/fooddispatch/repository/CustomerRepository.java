package com.fooddispatch.repository;

import java.sql.SQLException;
import java.sql.Statement;

import com.fooddispatch.database.Database;
import com.fooddispatch.model.Customer;
import com.fooddispatch.util.Passwords;

public class CustomerRepository {

    public Customer create(String name, String phone, String password) throws SQLException {
        String hash = Passwords.hash(password);
        String sql = "INSERT INTO customers(name, phone, password_hash) VALUES (?, ?, ?)";
        try (var connection = Database.getConnection();
             var statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.setString(2, phone);
            statement.setString(3, hash);
            statement.executeUpdate();
            try (var keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return new Customer(keys.getInt(1), name, phone);
                }
            }
        }
        throw new SQLException("Customer ID was not generated.");
    }

    public Customer authenticate(String phone, String password) throws SQLException {
        String sql = "SELECT customer_id, name, password_hash FROM customers WHERE phone=?";
        try (var connection = Database.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, phone);
            try (var rows = statement.executeQuery()) {
                if (rows.next() && Passwords.matches(password, rows.getString("password_hash"))) {
                    return new Customer(rows.getInt("customer_id"), rows.getString("name"), phone);
                }
                return null;
            }
        }
    }
}
