-- =========================================
-- V1__init.sql
-- Inicialización de la db de la tienda yachay churay
-- =========================================

-- Tabla de usuarios
CREATE TABLE users (
    id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    mail VARCHAR(150) UNIQUE NOT NULL,
    phone_number VARCHAR(30) NOT NULL
);

-- Tabla de administradores
CREATE TABLE admins (
    id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    mail VARCHAR(150) UNIQUE NOT NULL,
    phone_number VARCHAR(30) NOT NULL,
    admin_id VARCHAR(50) UNIQUE NOT NULL
);

-- Tabla padre: productos genéricos
CREATE TABLE products (
    id SERIAL PRIMARY KEY,
    title VARCHAR(100) NOT NULL,
    description TEXT,
    stock INT DEFAULT 0,
    price NUMERIC(10,2) NOT NULL,
    type VARCHAR(50) NOT NULL  -- tipo de producto (garment,)
);

-- Tabla hija: (Garment)
CREATE TABLE garments (
    id SERIAL PRIMARY KEY,
    product_id INT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    material_textile VARCHAR(100) NOT NULL
);

-- Tabla de pedidos (orders)
CREATE TABLE orders (
    id SERIAL PRIMARY KEY,
    user_id INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    total NUMERIC(10,2) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Tabla intermedia: productos en cada pedido
CREATE TABLE order_items (
    id SERIAL PRIMARY KEY,
    order_id INT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_id INT NOT NULL REFERENCES products(id),
    quantity INT DEFAULT 1,
    subtotal NUMERIC(10,2) NOT NULL
);

-- Tabla de carrito
CREATE TABLE carts (
    id SERIAL PRIMARY KEY,
    user_id INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Tabla intermedia: productos en el carrito
CREATE TABLE cart_items (
    id SERIAL PRIMARY KEY,
    cart_id INT NOT NULL REFERENCES carts(id) ON DELETE CASCADE,
    product_id INT NOT NULL REFERENCES products(id),
    quantity INT DEFAULT 1
);
