-- Seed users (same as the monolith): admin / admin123 (manager), guest / guest123 (guest)
INSERT INTO "user" (id, uid, name, password, status, role, register_time, gmt_create, gmt_modified) VALUES
(1, 'admin', 'admin', '$2a$10$Ia0RNpJpsE7y.VGIGtgLdOoHLyJvlk6tzQbvqpiYqwa/JsCPMUo6q', 0, 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00', '2026-01-01 00:00:00'),
(2, 'guest', 'alice', '$2a$10$Cpv6yorUPaOqxXZgUdmfweDJfBx4dvnAC59Mu1wWrx4kLBX4UtjDq', 0, 0, '2026-01-02 00:00:00', '2026-01-02 00:00:00', '2026-01-02 00:00:00');

ALTER TABLE "user" ALTER COLUMN id RESTART WITH 3;
