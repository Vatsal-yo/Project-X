-- Run once on the original database. For a fresh install, use schema.sql instead.
USE food_delivery;
ALTER TABLE customers ADD COLUMN password_hash VARCHAR(150) NULL;
ALTER TABLE restaurants ADD COLUMN deleted_at TIMESTAMP NULL DEFAULT NULL;
ALTER TABLE food_items ADD COLUMN deleted_at TIMESTAMP NULL DEFAULT NULL;
ALTER TABLE delivery_partners ADD COLUMN deleted_at TIMESTAMP NULL DEFAULT NULL;
