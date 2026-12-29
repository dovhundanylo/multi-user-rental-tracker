-- sample-data.sql — seeded data for the multi-user rental tracker.
--
-- Prerequisites: tables must already exist (run schema.sql or start the app once).
-- Load: sqlite3 app.db < sample-data.sql
-- Reset: delete app.db, recreate tables, then load this file again.
--
-- All passwords are stored as bcrypt hashes (never plaintext).
-- Test credentials:
--   liisa  / liisa123
--   meelis / meelis123
--   marili / marili123
--   siim   / siim123

-- 4 users with bcrypt-hashed passwords (cost 10, compatible with Password4j).
INSERT OR IGNORE INTO users (id, username, password) VALUES
  (1, 'liisa',  '$2b$10$0S8eUM.lgA68UUy0fXa88uzachmW9bLFsh5673vmlaZx2W8MO//ki'),
  (2, 'meelis', '$2b$10$ySD9CPKRgvAzdFeF2MHhaOtKSC.POYCOTIcjAjTOR1q3.R4g.1fQy'),
  (3, 'marili', '$2b$10$AYAoxE4BrGlab9P0Ch00SOn1hsbIUEl/BN3QnokVa2l.8KQO52UJi'),
  (4, 'siim',   '$2b$10$42lqkTNXUQkCH6dzvh1BOueR3H4Xm48XYl3nMURCGtDJhmLwDBtqa');

-- 14 items distributed across all 4 users (6 available, 6 rented, 2 unlisted).
INSERT OR IGNORE INTO listed_items (item_id, owner_id, item_name, description, cost_per_day, status) VALUES
  (1,  1, 'Ladder',          '6-step aluminium ladder',   5, 'available'),
  (2,  1, 'Drill',           'Cordless hammer drill',     4, 'rented'),
  (3,  1, 'Tent',            '4-person dome tent',        8, 'unlisted'),
  (4,  1, 'Pressure washer', 'Electric, 110 bar',         7, 'available'),
  (5,  2, 'Sander',          'Random orbital sander',     3, 'available'),
  (6,  2, 'Chainsaw',        'Petrol, 40cm bar',          9, 'rented'),
  (7,  2, 'Gazebo',          '3x3m pop-up gazebo',        6, 'available'),
  (8,  2, 'Wheelbarrow',     '90L builder''s barrow',     2, 'available'),
  (9,  3, 'Hedge trimmer',   'Electric, 60cm blade',      4, 'available'),
  (10, 3, 'Tile cutter',     'Manual, 600mm',             5, 'rented'),
  (11, 3, 'Cement mixer',    '120L drum',                12, 'rented'),
  (12, 4, 'Scaffold tower',  '4m working height',        15, 'rented'),
  (13, 4, 'Generator',       'Petrol, 2.2kW',            10, 'rented'),
  (14, 4, 'Jigsaw',          'Corded, variable speed',    3, 'unlisted');

-- 6 active rentals + 1 closed rental for history.
-- Every rental is between different users (renter_id != owner_id).
INSERT OR IGNORE INTO rentals (rental_id, item_id, renter_id, start_time, end_time, returned_at, status) VALUES
  (1, 2,  2, '2026-06-16 14:30', '2026-06-19 14:30', NULL,               'active'),
  (2, 6,  3, '2026-06-17 09:00', '2026-06-20 09:00', NULL,               'active'),
  (3, 10, 4, '2026-06-15 12:00', '2026-06-18 12:00', NULL,               'active'),
  (4, 11, 2, '2026-06-18 10:00', '2026-06-22 10:00', NULL,               'active'),
  (5, 12, 3, '2026-06-14 08:00', '2026-06-17 08:00', NULL,               'active'),
  (6, 13, 1, '2026-06-17 16:00', '2026-06-21 16:00', NULL,               'active'),
  (7, 1,  4, '2026-06-01 10:00', '2026-06-05 10:00', '2026-06-05 12:10', 'closed');