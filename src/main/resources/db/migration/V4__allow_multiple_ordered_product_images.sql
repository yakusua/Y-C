ALTER TABLE product_images
    DROP CONSTRAINT product_images_product_id_key;

ALTER TABLE product_images
    ADD COLUMN position INT NOT NULL DEFAULT 0;

CREATE UNIQUE INDEX product_images_product_position_unique
    ON product_images (product_id, position);
