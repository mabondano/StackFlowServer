-- StackFlowServer v2, step C2.3: the users of v1 fit the contract UserDTO (decided with the user, 08.12.2026).
--
-- UserDTO needs createdAt and at least one role. In stackflowdb:
--   - every v1 user has created_at = NULL (v1 inserted NULL instead of letting the default work). The real date is
--     unknown, so it becomes the date of this migration.
--   - a user without any role (alice) gets VIEWER, the role with the fewest rights.
-- On a database without such rows (stackflowdb_test) nothing changes.

UPDATE users SET created_at = CURRENT_TIMESTAMP WHERE created_at IS NULL;

INSERT INTO user_roles (user_id, role_id)
  SELECT u.id, r.id
  FROM users u
  JOIN roles r ON r.name = 'VIEWER'
  WHERE NOT EXISTS (SELECT 1 FROM user_roles ur WHERE ur.user_id = u.id);
