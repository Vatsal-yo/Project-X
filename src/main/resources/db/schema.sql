CREATE DATABASE IF NOT EXISTS food_delivery;
USE food_delivery;

CREATE TABLE IF NOT EXISTS customers (
  customer_id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  phone VARCHAR(20) NOT NULL UNIQUE,
  password_hash VARCHAR(150) NOT NULL
);
CREATE TABLE IF NOT EXISTS restaurants (
  restaurant_id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  location VARCHAR(150) NOT NULL,
  deleted_at TIMESTAMP NULL DEFAULT NULL
);
CREATE TABLE IF NOT EXISTS food_items (
  food_id INT AUTO_INCREMENT PRIMARY KEY,
  restaurant_id INT NOT NULL,
  name VARCHAR(100) NOT NULL,
  price DECIMAL(10,2) NOT NULL,
  available BOOLEAN NOT NULL DEFAULT TRUE,
  deleted_at TIMESTAMP NULL DEFAULT NULL,
  FOREIGN KEY (restaurant_id) REFERENCES restaurants(restaurant_id)
);
CREATE TABLE IF NOT EXISTS delivery_partners (
  partner_id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  available BOOLEAN NOT NULL DEFAULT TRUE,
  completed_deliveries INT NOT NULL DEFAULT 0,
  deleted_at TIMESTAMP NULL DEFAULT NULL
);
CREATE TABLE IF NOT EXISTS orders (
  order_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  customer_id INT NOT NULL,
  restaurant_id INT NOT NULL,
  total_amount DECIMAL(10,2) NOT NULL,
  status VARCHAR(40) NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (customer_id) REFERENCES customers(customer_id),
  FOREIGN KEY (restaurant_id) REFERENCES restaurants(restaurant_id)
);
CREATE TABLE IF NOT EXISTS order_items (
  order_item_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id BIGINT NOT NULL,
  food_id INT NOT NULL,
  quantity INT NOT NULL,
  item_price DECIMAL(10,2) NOT NULL,
  FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE,
  FOREIGN KEY (food_id) REFERENCES food_items(food_id)
);
CREATE TABLE IF NOT EXISTS deliveries (
  delivery_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id BIGINT NOT NULL UNIQUE,
  partner_id INT NULL,
  status VARCHAR(40) NOT NULL,
  FOREIGN KEY (order_id) REFERENCES orders(order_id),
  FOREIGN KEY (partner_id) REFERENCES delivery_partners(partner_id)
);

INSERT INTO restaurants(name, location)
SELECT 'Spice Route', 'Sector 9' WHERE NOT EXISTS (SELECT 1 FROM restaurants WHERE name='Spice Route');
INSERT INTO restaurants(name, location)
SELECT 'Pizza Point', 'Sector 15' WHERE NOT EXISTS (SELECT 1 FROM restaurants WHERE name='Pizza Point');
INSERT INTO restaurants(name, location)
SELECT 'Burger Barn', 'City Centre' WHERE NOT EXISTS (SELECT 1 FROM restaurants WHERE name='Burger Barn');

INSERT INTO food_items(restaurant_id,name,price,available)
SELECT r.restaurant_id, x.name, x.price, TRUE FROM restaurants r JOIN (
 SELECT 'Spice Route' restaurant_name,'Paneer Tikka' name,220.00 price UNION ALL
 SELECT 'Spice Route','Veg Biryani',180.00 UNION ALL
 SELECT 'Spice Route','Butter Naan',45.00 UNION ALL
 SELECT 'Pizza Point','Margherita Pizza',199.00 UNION ALL
 SELECT 'Pizza Point','Farmhouse Pizza',299.00 UNION ALL
 SELECT 'Pizza Point','Garlic Bread',129.00 UNION ALL
 SELECT 'Burger Barn','Classic Burger',149.00 UNION ALL
 SELECT 'Burger Barn','Cheese Burger',189.00 UNION ALL
 SELECT 'Burger Barn','French Fries',99.00
) x ON x.restaurant_name=r.name
WHERE NOT EXISTS (SELECT 1 FROM food_items f WHERE f.restaurant_id=r.restaurant_id AND f.name=x.name);

INSERT INTO delivery_partners(name,available)
SELECT 'Rahul',TRUE WHERE NOT EXISTS (SELECT 1 FROM delivery_partners WHERE name='Rahul');
INSERT INTO delivery_partners(name,available)
SELECT 'Aman',TRUE WHERE NOT EXISTS (SELECT 1 FROM delivery_partners WHERE name='Aman');
INSERT INTO delivery_partners(name,available)
SELECT 'Karan',TRUE WHERE NOT EXISTS (SELECT 1 FROM delivery_partners WHERE name='Karan');
