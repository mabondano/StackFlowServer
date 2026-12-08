-- StackFlowServer v2, step C1.7: the roles of v1 give way to the roles of Annex A.5 (decided with the user,
-- 08.12.2026).
--
-- stackflowdb still has the v1 roles ROLE_SUPERADMIN and ROLE_NORMAL (see C1.4):
--   ROLE_NORMAL     -> ANALYST: the users keep their row in user_roles under the new role.
--   ROLE_SUPERADMIN -> no role. Only the v1 user 'admin' has it, with the password of the v1 test data. Without
--                      ADMIN, AdminBootstrapBean finds no administrator and gives 'admin' the role ADMIN and the
--                      password of STACKFLOW_ADMIN_PASSWORD.
-- Then the two v1 roles are deleted. On a database without the v1 roles (stackflowdb_test) nothing changes.

INSERT IGNORE INTO user_roles (user_id, role_id)
  SELECT ur.user_id, r_new.id
  FROM user_roles ur
  JOIN roles r_old ON r_old.id = ur.role_id AND r_old.name = 'ROLE_NORMAL'
  JOIN roles r_new ON r_new.name = 'ANALYST';

DELETE ur FROM user_roles ur
  JOIN roles r ON r.id = ur.role_id
  WHERE r.name IN ('ROLE_SUPERADMIN', 'ROLE_NORMAL');

DELETE FROM roles WHERE name IN ('ROLE_SUPERADMIN', 'ROLE_NORMAL');
