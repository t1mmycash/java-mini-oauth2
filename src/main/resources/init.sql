-- ============================================================
--  Demo Credentials
-- ============================================================
--  Users:
--    alice / password  -> PAYMENTS_ADMIN  (payments:read, payments:write)
--    bob   / password  -> PAYMENTS_READER (payments:read)
--  Client:
--    payments-service / secret -> scopes from oauth.client-scopes config
-- ============================================================

-- ============================================================
--  Clean up existing data
-- ============================================================
DELETE FROM user_roles;
DELETE FROM role_permissions;
DELETE FROM refresh_tokens;
DELETE FROM users;
DELETE FROM roles;
DELETE FROM permissions;
DELETE FROM clients;

-- ============================================================
--  Seed Permissions
-- ============================================================
INSERT INTO permissions (id, name) VALUES
    (1, 'payments:read'),
    (2, 'payments:write');

-- ============================================================
--  Seed Roles
-- ============================================================
INSERT INTO roles (id, name) VALUES
    (1, 'PAYMENTS_READER'),
    (2, 'PAYMENTS_ADMIN');

-- ============================================================
--  Assign Permissions to Roles
-- ============================================================
INSERT INTO role_permissions (role_id, permission_id) VALUES
    (1, 1),   -- PAYMENTS_READER -> payments:read
    (2, 1),   -- PAYMENTS_ADMIN  -> payments:read
    (2, 2);   -- PAYMENTS_ADMIN  -> payments:write

-- ============================================================
--  Seed Users (password: "password" for all)
-- ============================================================
INSERT INTO users (id, username, password_hash, info) VALUES
    (1, 'alice', '$2a$10$.0wviXh9W97TAikriFYR1efmY.QeSRcvM92MEpogcM1mk9flrmNjq', 'Alice - payments administrator'),
    (2, 'bob',   '$2a$10$.0wviXh9W97TAikriFYR1efmY.QeSRcvM92MEpogcM1mk9flrmNjq', 'Bob - payments reader');

-- ============================================================
--  Assign Roles to Users
-- ============================================================
INSERT INTO user_roles (user_id, role_id) VALUES
    (1, 2),   -- alice -> PAYMENTS_ADMIN
    (2, 1);   -- bob   -> PAYMENTS_READER

-- ============================================================
--  Seed Client (secret: "secret")
-- ============================================================
INSERT INTO clients (id, client_secret_hash, info) VALUES
    ('payments-service', '$2a$10$5E7IFqGEbJ08Wclo3vwcQuDAxPH6XlsiFQRtSkMjGpcH4wjOz6skq', 'Demo confidential client application');

-- ============================================================
--  Reset Identity Sequences
-- ============================================================
ALTER TABLE users ALTER COLUMN id RESTART WITH 100;
ALTER TABLE roles ALTER COLUMN id RESTART WITH 100;
ALTER TABLE permissions ALTER COLUMN id RESTART WITH 100;