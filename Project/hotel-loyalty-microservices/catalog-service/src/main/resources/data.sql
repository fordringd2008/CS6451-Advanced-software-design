-- Reward products (same as the monolith)
INSERT INTO product (id, pid, name, image_url, total_points_required, min_points_required, total_stock, remaining_stock, gmt_create, gmt_modified) VALUES
(1, 'P-001', 'Breakfast Buffet Voucher',   'https://images.example.com/breakfast.jpg',  500,  500, 200, 200, '2026-01-03 00:00:00', '2026-01-03 00:00:00'),
(2, 'P-002', 'Afternoon Tea for Two',      'https://images.example.com/afternoon-tea.jpg', 800, 800, 100, 100, '2026-01-03 00:00:00', '2026-01-03 00:00:00'),
(3, 'P-003', 'Executive Lounge Day Pass',  'https://images.example.com/lounge.jpg',  1500, 1500,  50,  50, '2026-01-03 00:00:00', '2026-01-03 00:00:00'),
(4, 'P-004', 'Spa Day Pass',               'https://images.example.com/spa.jpg',      3000, 1000,  50,  50, '2026-01-03 00:00:00', '2026-01-03 00:00:00'),
(5, 'P-005', 'Room Upgrade Voucher',       'https://images.example.com/room-upgrade.jpg', 8000, 3000, 30, 30, '2026-01-03 00:00:00', '2026-01-03 00:00:00'),
(6, 'P-006', 'Weekend Stay Package',       'https://images.example.com/weekend-stay.jpg', 15000, 5000, 10, 10, '2026-01-03 00:00:00', '2026-01-03 00:00:00');

ALTER TABLE product ALTER COLUMN id RESTART WITH 7;
