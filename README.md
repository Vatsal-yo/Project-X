# Real-Time Order Kitchen & Delivery Dispatch Simulator

A Core Java CLI that uses JDBC and MySQL to simulate order placement, kitchen preparation and delivery.

## Requirements and setup

Use JDK 17 or newer, Maven 3.8+, and MySQL 8.

- **New database:** Run `src/main/resources/db/schema.sql` in MySQL Workbench. It creates the seven existing tables and sample data.
- **Upgrading the original project:** Run `src/main/resources/db/upgrade-existing.sql` once. It adds four columns and keeps existing customer IDs, orders and delivery records.

Set these environment variables in the PowerShell terminal where you will launch the project:

```powershell
$env:FOOD_DB_USER = "root"
$env:FOOD_DB_PASSWORD = "your_mysql_password"
$env:FOOD_ADMIN_PASSWORD = "choose-your-own-admin-password"
mvn clean package
java -jar target/food-dispatch-cli-1.0.0-jar-with-dependencies.jar
```

The default database URL is `jdbc:mysql://localhost:3306/food_delivery?useSSL=false&serverTimezone=UTC`. Set `FOOD_DB_URL` if your MySQL host, port or database differs. Admin login uses the password from `FOOD_ADMIN_PASSWORD` for the single admin account.

New customers register with their name, phone and password. For a customer registered before the upgrade, use **Admin Dashboard → Set an existing customer's first password**. Enter the customer's registered phone and an initial password. This option only works for a customer who has never had a password. Use a regular terminal to enter passwords without displaying them. Some IDE consoles use the visible text input fallback.

## Features and demo checklist

1. Log in as admin. Add a restaurant, one menu item and a delivery partner. Edit the item price and check the active list.
2. Register and log in as a customer. Place an order and choose **Track this order** at checkout. Refresh to see the kitchen status, **OUT_FOR_DELIVERY** with the partner's name, and **DELIVERED**.
3. Log in as a different customer and enter the first customer's order ID. Tracking should show that the order was not found in this customer's history.
4. Log in as admin. Soft-delete a restaurant, menu item or delivery partner. Use **View deleted and restore** to locate and restore each record. Verify that delivered orders remain visible in the customer's history and admin reports.
5. Try registering with a duplicate phone, using the wrong password or entering a price like `0` or `10.999`. Verify the CLI reports the problem.

## Code walkthrough

- `Main` handles customer menus and keeps the logged-in customer in the current menu. `AdminMenu` handles the admin session and record management.
- The repositories run JDBC queries using `PreparedStatement`. `OrderRepository` checks the cart and saves the order, order items and delivery record in one transaction. Customer tracking filters by both order ID and customer ID.
- The `deleted_at` column marks soft deletion. Restore clears it. The delivery partner's existing `available` column tracks whether the partner is busy. Assignment checks both columns.
- `OrderService` adds the saved order ID to the kitchen queue. `KitchenWorker` simulates preparation for five seconds, then sends the ID to the delivery queue. `DeliveryWorker` assigns an eligible partner and simulates travel for ten seconds. The main thread stays available for tracking. The queues use `synchronized`, `wait()` and `notifyAll()`.
- `Passwords` uses Java's built-in PBKDF2 with a random salt. MySQL stores the salt and derived hash. This is a small Java standard-library helper for login.

This project simulates delivery in a single CLI process. The in-memory queues do not resume automatically after a restart. On a normal exit, queued work finishes when partners are available. Orders still waiting for a partner stay in MySQL.
