-- StackFlowServer v2, step C5.3: the history outlives the user who made the change (decided with the user, 10.12.2026).
--
-- Each entry keeps the user name as text. When a user is deleted, user_id becomes NULL and the name stays.

-- The foreign key has another name in a database that comes from v1, so its name is looked up.
SET @fk = (SELECT MAX(constraint_name) FROM information_schema.key_column_usage
  WHERE table_schema = DATABASE() AND table_name = 'history' AND column_name = 'user_id'
    AND referenced_table_name = 'users');
SET @drop_fk = IF(@fk IS NULL, 'DO 0', CONCAT('ALTER TABLE history DROP FOREIGN KEY `', @fk, '`'));
PREPARE drop_fk FROM @drop_fk;
EXECUTE drop_fk;
DEALLOCATE PREPARE drop_fk;

ALTER TABLE history
  MODIFY user_id BIGINT NULL,
  ADD COLUMN username VARCHAR(100) NULL AFTER user_id;

UPDATE history h JOIN users u ON u.id = h.user_id SET h.username = u.username;

ALTER TABLE history
  ADD CONSTRAINT fk_history_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL;
