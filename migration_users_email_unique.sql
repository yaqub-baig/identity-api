-- Makes users.email unique. MySQL 8.x. Safe to run more than once.
-- Run BEFORE deploying the version that declares uk_users_email: Hibernate's ddl-auto=update
-- cannot add the index while duplicates exist (it only logs a warning).

-- 1. Normalize: blank emails become NULL (NULLs may repeat under a unique index),
--    the rest are trimmed and lower-cased to match EmailNormalizer.
UPDATE users SET email = NULL WHERE email IS NOT NULL AND TRIM(email) = '';
UPDATE users SET email = LOWER(TRIM(email)) WHERE email IS NOT NULL AND email <> LOWER(TRIM(email));

-- 2. List remaining duplicates. If this returns rows, decide per email which account keeps it
--    (usually the verified one) and set the others' email to NULL, then run this script again.
SELECT email, COUNT(*) AS accounts, GROUP_CONCAT(id ORDER BY id) AS user_ids,
       GROUP_CONCAT(is_verified ORDER BY id) AS verified_flags
FROM users WHERE email IS NOT NULL
GROUP BY email HAVING COUNT(*) > 1;

-- 3. Add the unique index if it is missing. Fails with "Duplicate entry" while step 2 has rows.
SET @idx_exists := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME   = 'users'
      AND INDEX_NAME   = 'uk_users_email'
);
SET @ddl := IF(@idx_exists = 0,
    'ALTER TABLE users ADD UNIQUE INDEX uk_users_email (email)',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
