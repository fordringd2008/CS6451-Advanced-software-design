-- Points accounts for the two seed users (level / balance taken from the monolith's "user" rows)
INSERT INTO points_account (uid, level, current_point, gmt_create, gmt_modified) VALUES
('admin', 5, 0,    '2026-01-01 00:00:00', '2026-01-01 00:00:00'),
('guest', 2, 5000, '2026-01-02 00:00:00', '2026-01-02 00:00:00');

-- Points rules: level multipliers L1..L5 (same as the monolith)
INSERT INTO points_rule (prid, name, type, threshold, points_ratio, start_time, end_time, description, gmt_create, gmt_modified) VALUES
('PR-L1', 'Level 1 multiplier', 1, NULL, 100, NULL, NULL, 'Base earn rate for L1 members: order amount x 100%', '2026-01-01 00:00:00', '2026-01-01 00:00:00'),
('PR-L2', 'Level 2 multiplier', 1, NULL, 120, NULL, NULL, 'Earn rate for L2 members: order amount x 120%', '2026-01-01 00:00:00', '2026-01-01 00:00:00'),
('PR-L3', 'Level 3 multiplier', 1, NULL, 150, NULL, NULL, 'Earn rate for L3 members: order amount x 150%', '2026-01-01 00:00:00', '2026-01-01 00:00:00'),
('PR-L4', 'Level 4 multiplier', 1, NULL, 180, NULL, NULL, 'Earn rate for L4 members: order amount x 180%', '2026-01-01 00:00:00', '2026-01-01 00:00:00'),
('PR-L5', 'Level 5 multiplier', 1, NULL, 200, NULL, NULL, 'Earn rate for L5 members: order amount x 200%', '2026-01-01 00:00:00', '2026-01-01 00:00:00');
