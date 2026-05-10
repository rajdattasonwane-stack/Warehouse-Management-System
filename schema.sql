-- ============================================================
--  WareHouse Pro -- Inventory Management System
--  Database Schema
-- ============================================================

CREATE DATABASE IF NOT EXISTS inventory_db;
USE inventory_db;

-- ── Suppliers ────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS suppliers (
    id      INT AUTO_INCREMENT PRIMARY KEY,
    name    VARCHAR(150) NOT NULL,
    contact VARCHAR(100),
    email   VARCHAR(100),
    phone   VARCHAR(30),
    address VARCHAR(255)
);

-- ── Warehouses ───────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS warehouses (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    name      VARCHAR(150) NOT NULL,
    location  VARCHAR(255),
    capacity  INT DEFAULT 0
);

-- ── Products ─────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS products (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(150) NOT NULL,
    sku          VARCHAR(60)  UNIQUE NOT NULL,
    category     VARCHAR(80),
    price        DECIMAL(10,2) DEFAULT 0.00,
    quantity     INT DEFAULT 0,
    reorder_level INT DEFAULT 10,
    supplier_id  INT,
    warehouse_id INT,
    FOREIGN KEY (supplier_id)  REFERENCES suppliers(id)  ON DELETE SET NULL,
    FOREIGN KEY (warehouse_id) REFERENCES warehouses(id) ON DELETE SET NULL
);

-- ── Orders (stock movements) ─────────────────────────────────
CREATE TABLE IF NOT EXISTS orders (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    product_id INT NOT NULL,
    quantity   INT NOT NULL,
    order_type ENUM('IN','OUT') NOT NULL,
    notes      VARCHAR(255),
    order_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
);

-- ── Seed data ────────────────────────────────────────────────
INSERT INTO suppliers (name, contact, email, phone, address) VALUES
  ('Tata Steel Ltd',     'Ravi Kumar',   'ravi@tatasteel.com',       '+91 98765 43210', 'Mumbai, MH'),
  ('Reliance Polymers',  'Sunita Mehta', 'sunita@reliancepoly.com',  '+91 99001 12345', 'Pune, MH');

INSERT INTO warehouses (name, location, capacity) VALUES
  ('Pune Central Depot', 'Pimpri-Chinchwad, Pune', 10000),
  ('Hinjawadi Store',    'Hinjawadi Phase 1, Pune', 5000);

INSERT INTO products (name, sku, category, price, quantity, reorder_level, supplier_id, warehouse_id) VALUES
  ('Steel Bolt M8',   'SB-M8-001',  'Hardware',   2.50,  450,  50,  1, 1),
  ('PVC Pipe 1in',    'PVC-1IN-002','Plumbing',   85.00,  8,   20,  2, 1),
  ('Hex Nut M8',      'HN-M8-003',  'Hardware',   1.20,  980, 100,  1, 2),
  ('Copper Wire 2mm', 'CW-2MM-004', 'Electrical', 220.00, 5,   15,  2, 2),
  ('Safety Gloves L', 'SG-L-005',   'Safety',     145.00, 200, 30,  1, 1);

INSERT INTO orders (product_id, quantity, order_type, notes) VALUES
  (1, 200, 'IN',  'Initial stock'),
  (2,  12, 'OUT', 'Site delivery');
