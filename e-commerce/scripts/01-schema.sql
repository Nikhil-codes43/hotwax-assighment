-- Drop tables if they exist to start fresh
DROP TABLE IF EXISTS Order_Items;
DROP TABLE IF EXISTS Orders;

-- Create Orders Table
CREATE TABLE Orders (
    order_id INT AUTO_INCREMENT PRIMARY KEY,
    customer_name VARCHAR(100) NOT NULL,
    order_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    total_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    status ENUM('PENDING', 'SHIPPED', 'DELIVERED', 'CANCELLED') DEFAULT 'PENDING'
);

-- Create Order_Items Table
CREATE TABLE Order_Items (
    item_id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL,
    product_name VARCHAR(100) NOT NULL,
    quantity INT NOT NULL,
    price_per_unit DECIMAL(10, 2) NOT NULL,
    FOREIGN KEY (order_id) REFERENCES Orders(order_id) ON DELETE CASCADE
);

-- Seed Data for Orders
INSERT INTO Orders (customer_name, total_amount, status) VALUES 
('John Doe', 150.50, 'PENDING'),
('Jane Smith', 89.99, 'SHIPPED');

-- Seed Data for Order_Items
INSERT INTO Order_Items (order_id, product_name, quantity, price_per_unit) VALUES 
(1, 'Wireless Mouse', 2, 25.25),
(1, 'Mechanical Keyboard', 1, 100.00),
(2, 'USB-C Cable', 3, 29.99);
