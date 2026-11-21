-- Payment methods (UC3 / PaymentTypeEnum Type 1/2/3)
INSERT INTO payment_method (id, pmid, name, description, gmt_create, gmt_modified) VALUES
(1, 'PM-1', 'Points Only',       'Pay entirely with points', '2026-01-01 00:00:00', '2026-01-01 00:00:00'),
(2, 'PM-2', 'Points + Cash',     'Pay with points plus a cash supplement', '2026-01-01 00:00:00', '2026-01-01 00:00:00'),
(3, 'PM-3', 'Points + Voucher',  'Pay with points plus a voucher supplement', '2026-01-01 00:00:00', '2026-01-01 00:00:00');

ALTER TABLE payment_method ALTER COLUMN id RESTART WITH 4;
