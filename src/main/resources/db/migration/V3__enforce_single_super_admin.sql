-- Enforces at most ONE SUPER_ADMIN row at the database level (race-condition proof).
-- Forward-only rollback note: ship a new V4 migration running DROP INDEX IF EXISTS uk_single_super_admin;
-- Note for huge live tables (millions of rows): disable transaction wrapping in Flyway
-- and use CREATE UNIQUE INDEX CONCURRENTLY so writes are never blocked.

CREATE UNIQUE INDEX IF NOT EXISTS uk_single_super_admin
    ON users (role)
    WHERE role = 'SUPER_ADMIN';
