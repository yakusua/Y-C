CREATE TABLE order_shipping_locations (
    id SERIAL PRIMARY KEY,
    order_id INT NOT NULL UNIQUE REFERENCES orders(id) ON DELETE CASCADE,
    recipient_name VARCHAR(100) NOT NULL,
    address_line VARCHAR(255) NOT NULL,
    neighborhood VARCHAR(100) NOT NULL,
    city VARCHAR(100) NOT NULL,
    department VARCHAR(100) NOT NULL,
    postal_code VARCHAR(20),
    reference_notes TEXT,
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    place_id VARCHAR(255),
    location_accuracy_m DOUBLE PRECISION,
    CONSTRAINT order_shipping_location_coordinates_pair
        CHECK ((latitude IS NULL) = (longitude IS NULL)),
    CONSTRAINT order_shipping_location_latitude_range
        CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
    CONSTRAINT order_shipping_location_longitude_range
        CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180),
    CONSTRAINT order_shipping_location_accuracy_nonnegative
        CHECK (location_accuracy_m IS NULL OR location_accuracy_m >= 0)
);
