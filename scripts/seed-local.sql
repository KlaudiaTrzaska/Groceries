
-- Local development seed data
-- Run manually against the local PostgreSQL database only.

BEGIN;

-- Check for conflicting product IDs or names.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM products p
        JOIN (
            VALUES
                ('seed-milk-001', 'Milk'),
                ('seed-bread-001', 'Bread'),
                ('seed-butter-001', 'Butter')
        ) AS expected(id, name)
            ON p.id = expected.id
            OR p.name = expected.name
        WHERE p.id IS DISTINCT FROM expected.id
           OR p.name IS DISTINCT FROM expected.name
    ) THEN
        RAISE EXCEPTION
            'Conflicting product data. Check existing product names and IDs.';
    END IF;
END $$;

-- Check for conflicting discount IDs or product names.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM discounts d
        JOIN (
            VALUES
                ('seed-butter-discount-001', 'Butter'),
                ('seed-milk-discount-001', 'Milk')
        ) AS expected(id, product_name)
            ON d.id = expected.id
            OR d.product_name = expected.product_name
        WHERE d.id IS DISTINCT FROM expected.id
           OR d.product_name IS DISTINCT FROM expected.product_name
    ) THEN
        RAISE EXCEPTION
            'Conflicting discount data. Check existing discount names and IDs.';
    END IF;
END $$;

-- Insert or restore sample products.
INSERT INTO products (id, name, price)
VALUES
    ('seed-milk-001', 'Milk', 5.50),
    ('seed-bread-001', 'Bread', 8.00),
    ('seed-butter-001', 'Butter', 10.00)
ON CONFLICT (id) DO UPDATE SET
    name = EXCLUDED.name,
    price = EXCLUDED.price;

-- Insert or restore sample discounts.
INSERT INTO discounts (
    id, product_name, threshold,
    type_of_discount, discount
)
VALUES
    (
        'seed-butter-discount-001',
        'Butter', 3, 'percentage', 0.2
    ),
    (
        'seed-milk-discount-001',
        'Milk', 5, 'gratis', 1.0
    )
ON CONFLICT (id) DO UPDATE SET
    product_name = EXCLUDED.product_name,
    threshold = EXCLUDED.threshold,
    type_of_discount = EXCLUDED.type_of_discount,
    discount = EXCLUDED.discount;

COMMIT;
