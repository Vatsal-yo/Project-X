package com.fooddispatch.app;

import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

import com.fooddispatch.concurrency.DeliveryWorker;
import com.fooddispatch.concurrency.KitchenWorker;
import com.fooddispatch.concurrency.WorkQueue;
import com.fooddispatch.database.Database;
import com.fooddispatch.model.Cart;
import com.fooddispatch.model.Customer;
import com.fooddispatch.model.FoodItem;
import com.fooddispatch.model.Restaurant;
import com.fooddispatch.repository.CustomerRepository;
import com.fooddispatch.repository.DeliveryRepository;
import com.fooddispatch.repository.OrderRepository;
import com.fooddispatch.repository.RestaurantRepository;
import com.fooddispatch.service.OrderService;
import com.fooddispatch.util.InputUtil;

public class Main {
    private final Scanner scanner = new Scanner(System.in);
    private final CustomerRepository customers = new CustomerRepository();
    private final RestaurantRepository restaurants = new RestaurantRepository();
    private final OrderRepository orders = new OrderRepository();
    private final WorkQueue<Long> kitchenQueue = new WorkQueue<>();
    private final WorkQueue<Long> deliveryQueue = new WorkQueue<>();
    private final OrderService orderService = new OrderService(orders, kitchenQueue);
    private final AdminMenu admin = new AdminMenu(scanner, orders);

    public static void main(String[] args) {
        new Main().start();
    }

    private void start() {
        try (var connection = Database.getConnection()) {
            System.out.println("Database connected successfully.");
        } catch (SQLException e) {
            System.out.println("Could not connect to MySQL: " + e.getMessage());
            return;
        }
        Thread kitchen = new Thread(new KitchenWorker(kitchenQueue, deliveryQueue, orders), "Kitchen-Worker");
        Thread delivery = new Thread(new DeliveryWorker(deliveryQueue, new DeliveryRepository(), orders), "Delivery-Worker");
        kitchen.start();
        delivery.start();

        try {
            mainMenu();
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed.");
        } finally {
            System.out.println("Finishing queued work before exit...");
            kitchenQueue.close();
            try {
                kitchen.join();
                deliveryQueue.close();
                delivery.join();
            } catch (InterruptedException e) {
                kitchen.interrupt();
                delivery.interrupt();
                Thread.currentThread().interrupt();
            }
            System.out.println("Thank you for using the simulator.");
        }
    }

    private void mainMenu() {
        while (true) {
            System.out.println("""

                FOOD DELIVERY SIMULATOR
                1. Register customer
                2. Customer login
                3. Admin login
                0. Exit
                """);
            try {
                switch (InputUtil.readInt(scanner, "Choose an option: ")) {
                    case 1 -> register();
                    case 2 -> login();
                    case 3 -> admin.open();
                    case 0 -> { return; }
                    default -> System.out.println("Invalid option.");
                }
            } catch (SQLException | IllegalArgumentException e) {
                System.out.println("Could not complete the action: " + e.getMessage());
            }
        }
    }

    private void register() throws SQLException {
        String name = InputUtil.readRequired(scanner, "Customer name: ", 100);
        String phone = InputUtil.readText(scanner, "Phone (10 digits): ");
        if (!phone.matches("[0-9]{10}")) {
    System.out.println("Phone number must contain exactly 10 digits.");
    return;
}
        String password = InputUtil.readPassword(scanner, "Password (8-128 characters): ");
        try {
            Customer customer = customers.create(name, phone, password);
            System.out.println("Registered as customer #" + customer.getId() + ". You can now log in.");
        } catch (java.sql.SQLIntegrityConstraintViolationException e) {
            System.out.println("That phone number is already registered.");
        }
    }

    private void login() throws SQLException {
        String phone = InputUtil.readText(scanner, "Phone (10 digits): ");
        if (!phone.matches("[0-9]{10}")) {
            System.out.println("Phone number must contain exactly 10 digits.");
            return;
        }   
        String password = InputUtil.readPassword(scanner, "Password: ");
        Customer customer = customers.authenticate(phone, password);
        if (customer == null) {
            System.out.println("Incorrect phone number or password.");
            return;
        }
        System.out.println("Welcome, " + customer.getName() + ".");
        customerMenu(customer);
    }

    private void customerMenu(Customer customer) {
        while (true) {
            System.out.println("""

                CUSTOMER MENU
                1. Browse restaurants and menus
                2. Place an order
                3. Track my order
                4. View my order history
                0. Log out
                """);
            try {
                switch (InputUtil.readInt(scanner, "Choose an option: ")) {
                    case 1 -> {
                        Restaurant restaurant = chooseRestaurant();
                        if (restaurant != null) {
                            printMenu(restaurant.getId());
                        }
                    }
                    case 2 -> placeOrder(customer);
                    case 3 -> {
                        String id = InputUtil.readText(scanner, "Order ID: ");
                        trackOrder(customer, Long.parseLong(id));
                    }
                    case 4 -> printHistory(customer);
                    case 0 -> { return; }
                    default -> System.out.println("Invalid option.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Enter a valid order ID.");
            } catch (SQLException | IllegalArgumentException e) {
                System.out.println("Could not complete the action: " + e.getMessage());
            }
        }
    }

    private Restaurant chooseRestaurant() throws SQLException {
        List<Restaurant> list = restaurants.findAll();
        if (list.isEmpty()) {
            System.out.println("No restaurants are available.");
            return null;
        }
        list.forEach(System.out::println);
        int id = InputUtil.readInt(scanner, "Restaurant ID (0 to go back): ");
        if (id == 0) {
            return null;
        }
        return list.stream().filter(restaurant -> restaurant.getId() == id).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Choose a restaurant shown in the list."));
    }

    private List<FoodItem> printMenu(int restaurantId) throws SQLException {
        List<FoodItem> menu = restaurants.findMenu(restaurantId);
        if (menu.isEmpty()) {
            System.out.println("No menu items are available.");
        }
        menu.forEach(System.out::println);
        return menu;
    }

    private void placeOrder(Customer customer) throws SQLException {
        Restaurant restaurant = chooseRestaurant();
        if (restaurant == null) {
            return;
        }
        Cart cart = new Cart(restaurant.getId());
        while (true) {
            List<FoodItem> menu = printMenu(restaurant.getId());
            if (menu.isEmpty()) {
                return;
            }
            int id = InputUtil.readInt(scanner, "Food ID to add (0 to finish): ");
            if (id == 0) {
                break;
            }
            FoodItem item = menu.stream().filter(food -> food.getId() == id).findFirst().orElse(null);
            if (item == null) {
                System.out.println("Choose an item shown in the menu.");
                continue;
            }
            int quantity = InputUtil.readInt(scanner, "Quantity: ");
            try {
                cart.add(item, quantity);
                cart.print();
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            }
        }
        if (cart.isEmpty()) {
            System.out.println("No items selected.");
            return;
        }
        System.out.println(cart.formatBill());
        if (!InputUtil.readText(scanner, "Place this order? (y/n): ").equalsIgnoreCase("y")) {
            return;
        }
        long id = orderService.placeOrder(customer, cart);
        System.out.println("Order #" + id + " placed successfully.");
        if (chooseTrackingAction("Track this order")) {
            trackOrder(customer, id);
        }
    }

    private void trackOrder(Customer customer, long id) throws SQLException {
        do {
            var tracking = orders.findTracking(id, customer.getId());
            if (tracking == null) {
                System.out.println("Order not found in your order history.");
                return;
            }
            System.out.println(tracking.order());
            if (tracking.partnerName() != null) {
                System.out.println("Delivery partner: " + tracking.partnerName());
            }
        } while (chooseTrackingAction("Refresh status"));
    }

    private boolean chooseTrackingAction(String action) {
        while (true) {
            System.out.println("1. " + action);
            System.out.println("0. Return to customer menu");
            int choice = InputUtil.readInt(scanner, "Choose an option: ");
            if (choice == 0 || choice == 1) {
                return choice == 1;
            }
            System.out.println("Invalid option.");
        }
    }

    private void printHistory(Customer customer) throws SQLException {
        var history = orders.findByCustomer(customer.getId());
        if (history.isEmpty()) {
            System.out.println("No orders found.");
        }
        history.forEach(System.out::println);
    }
}
