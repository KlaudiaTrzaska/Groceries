
-- Local development seed data
-- Run manually against the local PostgreSQL database only.

BEGIN;

-- Insert sample products only if they do not exist.

INSERT INTO products (id, name, price)
SELECT gen_random_uuid()::text, 'Milk', 5.50
WHERE NOT EXISTS (
    SELECT 1 FROM products WHERE name = 'Milk'
);

INSERT INTO products (id, name, price)
SELECT gen_random_uuid()::text, 'Bread', 8.00
WHERE NOT EXISTS (
    SELECT 1 FROM products WHERE name = 'Bread'
);

INSERT INTO products (id, name, price)
SELECT gen_random_uuid()::text, 'Butter', 10.00
WHERE NOT EXISTS (
    SELECT 1 FROM products WHERE name = 'Butter'
);

-- Insert sample discounts only if they do not exist.

INSERT INTO discounts (
    id, product_name, threshold,
    type_of_discount, discount
)
SELECT
    gen_random_uuid()::text,
    'Butter',
    3,
    'percentage',
    0.2
WHERE NOT EXISTS (
    SELECT 1
    FROM discounts
    WHERE product_name = 'Butter'
);

INSERT INTO discounts (
    id, product_name, threshold,
    type_of_discount, discount
)
SELECT
    gen_random_uuid()::text,
    'Milk',
    5,
    'gratis',
    1.0
WHERE NOT EXISTS (
    SELECT 1
    FROM discounts
    WHERE product_name = 'Milk'
);
COMMIT;
