-- Adds permanent human-readable user_code with zero data loss (expand -> backfill -> contract).
-- Forward-only rollback note: stop writing/reading user_code in app code first;
-- if ever truly unused later, ship a new V3 migration to drop the constraint/column.

-- 1. Expand: add as NULLABLE first (safe on existing rows)
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS user_code VARCHAR(20);

-- 2. Backfill: populate any existing rows with no user_code yet
UPDATE users
SET user_code = (
    CASE role
        WHEN 'CUSTOMER' THEN 'CUS'
        WHEN 'VENDOR'   THEN 'VEN'
        WHEN 'ADMIN'    THEN 'ADM'
    END
) || '-' || UPPER(SUBSTRING(REPLACE(id::text, '-', ''), 1, 8))
WHERE user_code IS NULL;

-- 3. Contract: enforce NOT NULL and UNIQUE safely (idempotent check)
ALTER TABLE users
    ALTER COLUMN user_code SET NOT NULL;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'uk_users_user_code'
    ) THEN
        ALTER TABLE users ADD CONSTRAINT uk_users_user_code UNIQUE (user_code);
    END IF;
END $$;
