package com.fooddispatch.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Database {

    private static final String URL = System.getenv().getOrDefault("FOOD_DB_URL", "jdbc:mysql://localhost:3306/food_delivery?useSSL=false&serverTimezone=UTC");
    private static final String USER = System.getenv().getOrDefault("FOOD_DB_USER", "root");
    private static final String PASSWORD = System.getenv().getOrDefault("FOOD_DB_PASSWORD", "");

    private Database() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
