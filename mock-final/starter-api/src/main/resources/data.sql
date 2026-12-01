-- ProductLines
INSERT INTO productlines (product_line, text_description) VALUES
('Classic Cars', 'Attention car enthusiasts: Make your wildest car ownership dreams come true.'),
('Motorcycles', 'Our motorcycles are state of the art replicas of classic as well as contemporary motorcycle legends.'),
('Planes', 'Unique, diecast airplane and helicopter replicas suitable for collections and gifts.'),
('Ships', 'The perfect holiday or anniversary gift for executives, clients, friends, and family.');

-- Products (10 items)
INSERT INTO products (product_code, product_name, product_line, product_scale, product_vendor, product_description, quantity_in_stock, buy_price, msrp) VALUES
('S10_1949', '1952 Alpine Renault 1300', 'Classic Cars', '1:10', 'Classic Metal Creations', 'Turnable front wheels; steering function; detailed interior; detailed engine.', 7305, 98.58, 214.30),
('S12_1099', '1968 Ford Mustang', 'Classic Cars', '1:12', 'Autoart Studio Design', 'Hood, doors and trunk all open to reveal highly detailed interior features.', 68, 95.34, 194.57),
('S18_1129', '1993 Mazda RX-7', 'Classic Cars', '1:18', 'Highway 66 Mini Classics', 'This model features opening hood, opening doors, and detailed engine.', 3975, 83.51, 141.54),
('S10_1678', '1969 Harley Davidson Ultimate Chopper', 'Motorcycles', '1:10', 'Min Lin Diecast', 'This replica features working kickstand, front suspension, and steering.', 7933, 48.81, 95.70),
('S10_2016', '1996 Moto Guzzi 1100i', 'Motorcycles', '1:10', 'Highway 66 Mini Classics', 'Official Moto Guzzi logos and insignias, saddle bags located on side of motorcycle.', 6625, 68.99, 118.94),
('S18_1662', '1980s Black Hawk Helicopter', 'Planes', '1:18', 'Red Start Diecast', '1:18 scale replica of actual Army''s UH-60L BLACK HAWK Helicopter.', 5330, 77.27, 157.69),
('S24_1785', '1928 British Royal Navy Airplane', 'Planes', '1:24', 'Classic Metal Creations', 'Hand crafted diecast-like metal plane with spinning propeller.', 3627, 66.74, 109.42),
('S700_1691', 'American Airlines: B767-300', 'Planes', '1:700', 'Min Lin Diecast', 'Exact replia with official logos and insignias, plus display stand.', 5841, 51.15, 91.34),
('S18_3029', '1999 Yamaha Speed Boat', 'Ships', '1:18', 'Min Lin Diecast', 'Exact replica of 1999 Yamaha Speed Boat with display stand.', 4259, 51.61, 86.02),
('S700_2610', 'The USS Constitution Ship', 'Ships', '1:700', 'Red Start Diecast', 'All wood with canvas sails. Measures 31 1/2" Length x 22 3/8" High.', 7083, 33.97, 72.28);

-- Customers
INSERT INTO customers (customer_number, customer_name, country, credit_limit) VALUES
(101, 'Atelier graphique', 'France', 21000.00),
(102, 'Signal Gift Stores', 'USA', 71800.00),
(103, 'Australian Collectors', 'Australia', 117300.00),
(104, 'La Rochelle Gifts', 'France', 118200.00);

-- Orders
INSERT INTO orders (order_number, order_date, status, customer_number) VALUES
(5001, '2026-11-01', 'In Process', 101),
(5002, '2026-11-02', 'Shipped', 102),
(5003, '2026-11-03', 'In Process', 103),
(5004, '2026-11-04', 'Cancelled', 104);

-- Payments
INSERT INTO payments (id, customer_number, check_number, payment_date, amount) VALUES
(1, 101, 'HQ336336', '2026-10-15', 6066.78),
(2, 101, 'JM555205', '2026-10-20', 14571.44),
(3, 102, 'BO864823', '2026-10-25', 14191.12);
