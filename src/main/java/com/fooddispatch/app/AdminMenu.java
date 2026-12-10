package com.fooddispatch.app;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

import com.fooddispatch.repository.AdminRepository;
import com.fooddispatch.repository.AdminRepository.RecordType;
import com.fooddispatch.repository.OrderRepository;
import com.fooddispatch.util.InputUtil;

final class AdminMenu {
    private final Scanner scanner;
    
    private final OrderRepository orders;
    private final AdminRepository records = new AdminRepository();

    AdminMenu(Scanner scanner,  OrderRepository orders) {
        this.scanner = scanner;
        this.orders = orders;
    }

    void open() throws SQLException {
        String adminPassword = System.getenv("FOOD_ADMIN_PASSWORD");
        if (adminPassword == null || adminPassword.isBlank()) {
            System.out.println("Set FOOD_ADMIN_PASSWORD before launching to enable admin login.");
            return;
        }
        if (!InputUtil.readPassword(scanner, "Admin password: ").equals(adminPassword)) {
            System.out.println("Incorrect admin password.");
            return;
        }
        while (true) {
            System.out.println("""

                ADMIN DASHBOARD
                1. Order and revenue summary
                2. Manage restaurants
                3. Manage menu items
                4. Manage delivery partners
                0. Log out
                """);
            try {
                switch (InputUtil.readInt(scanner, "Choose an option: ")) {
                    case 1 -> printSummary();
                    case 2 -> manage(RecordType.RESTAURANT);
                    case 3 -> manage(RecordType.MENU_ITEM);
                    case 4 -> manage(RecordType.PARTNER);
                    case 0 -> { return; }
                    default -> System.out.println("Invalid option.");
                }
            } catch (SQLException | IllegalArgumentException e) {
                System.out.println("Could not complete the action: " + e.getMessage());
            }
        }
    }

    private void printSummary() throws SQLException {
        var counts = orders.statusCounts();
        System.out.println("Total orders: " + counts.values().stream().mapToInt(Integer::intValue).sum());
        counts.forEach((status, count) -> System.out.println(status + ": " + count));
        System.out.println("Delivered revenue by restaurant:");
        var revenue = orders.revenueByRestaurant();
        if (revenue.isEmpty()) {
            System.out.println("No delivered orders yet.");
        }
        revenue.forEach((name, total) -> System.out.println(name + ": Rs. " + total));
        System.out.println("Active delivery partners:");
        printRecords(records.list(RecordType.PARTNER, false));
    }

    private void manage(RecordType type) throws SQLException {
        while (true) {
            System.out.println("\nManaging " + type.name().toLowerCase().replace('_', ' ') + " records");
            System.out.println("""
                1. List active records
                2. Add
                3. Edit
                4. Soft delete
                5. View deleted and restore
                0. Back
                """);
            try {
                switch (InputUtil.readInt(scanner, "Choose an option: ")) {
                    case 1 -> printRecords(records.list(type, false));
                    case 2 -> add(type);
                    case 3 -> edit(type);
                    case 4 -> changeDeletion(type, true);
                    case 5 -> changeDeletion(type, false);
                    case 0 -> { return; }
                    default -> System.out.println("Invalid option.");
                }
            } catch (SQLException | IllegalArgumentException e) {
                System.out.println("Could not complete the action: " + e.getMessage());
            }
        }
    }

    private void add(RecordType type) throws SQLException {
        if (type == RecordType.MENU_ITEM) {
            printRecords(records.list(RecordType.RESTAURANT, false));
            int restaurantId = InputUtil.readInt(scanner, "Restaurant ID (0 to cancel): ");
            if (restaurantId == 0) {
                return;
            }
            String name = InputUtil.readRequired(scanner, "Name: ", 100);
            System.out.println(records.addMenuItem(restaurantId, name, readPrice())
                ? "Menu item added." : "Active restaurant not found.");
            return;
        }
        String name = InputUtil.readRequired(scanner, "Name: ", 100);
        if (type == RecordType.RESTAURANT) {
            records.addRestaurant(name, InputUtil.readRequired(scanner, "Location: ", 150));
        } else {
            records.addPartner(name);
        }
        System.out.println("Record added.");
    }

    private void edit(RecordType type) throws SQLException {
        int id = chooseRecord(records.list(type, false));
        if (id == 0) {
            return;
        }
        String name = InputUtil.readRequired(scanner, "Name: ", 100);
        boolean updated = switch (type) {
            case RESTAURANT -> records.editRestaurant(id, name, InputUtil.readRequired(scanner, "Location: ", 150));
            case MENU_ITEM -> records.editMenuItem(id, name, readPrice());
            case PARTNER -> records.editPartner(id, name);
        };
        System.out.println(updated ? "Record updated." : "Active record not found.");
    }

    private void changeDeletion(RecordType type, boolean delete) throws SQLException {
        int id = chooseRecord(records.list(type, !delete));
        if (id == 0) {
            return;
        }
        String action = delete ? "Soft delete" : "Restore";
        if (!InputUtil.readText(scanner, action + " record #" + id + "? (y/n): ").equalsIgnoreCase("y")) {
            return;
        }
        if (records.setDeleted(type, id, delete)) {
            System.out.println(delete ? "Record soft-deleted." : "Record restored.");
        } else {
            System.out.println("Record not found in the selected list.");
        }
    }

    private int chooseRecord(List<String> list) {
        printRecords(list);
        if (list.isEmpty()) {
            return 0;
        }
        int id = InputUtil.readInt(scanner, "Enter ID (0 to go back): ");
        if (id != 0 && list.stream().noneMatch(row -> row.startsWith("#" + id + " | "))) {
            throw new IllegalArgumentException("Choose an ID shown in the list.");
        }
        return id;
    }

    private void printRecords(List<String> list) {
        if (list.isEmpty()) {
            System.out.println("No records found.");
        }
        list.forEach(System.out::println);
    }

    private BigDecimal readPrice() {
        String value = InputUtil.readText(scanner, "Price in rupees: ");
        if (!value.matches("[0-9]{1,8}(\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException("Enter a price with up to 8 digits and 2 decimal places.");
        }
        BigDecimal price = new BigDecimal(value);
        if (price.signum() <= 0) {
            throw new IllegalArgumentException("Price must be greater than zero.");
        }
        return price;
    }
}
