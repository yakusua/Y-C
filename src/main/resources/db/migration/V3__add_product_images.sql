CREATE TABLE product_images (
    id SERIAL PRIMARY KEY,
    product_id INT NOT NULL UNIQUE REFERENCES products(id) ON DELETE CASCADE,
    location VARCHAR(255) NOT NULL UNIQUE,
    CONSTRAINT product_images_webp_location CHECK (location LIKE '%.webp')
);
