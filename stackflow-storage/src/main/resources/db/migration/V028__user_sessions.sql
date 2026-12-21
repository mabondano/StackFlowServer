-- StackFlowServer v2, step FS6: a login token is only valid if it is from after the last change of the password.
-- Milliseconds since 1970; 0 for users whose password has not changed since this step.

ALTER TABLE users ADD COLUMN sessions_from BIGINT NOT NULL DEFAULT 0;
