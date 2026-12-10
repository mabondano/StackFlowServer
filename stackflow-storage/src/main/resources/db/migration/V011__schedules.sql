-- StackFlowServer v2, step D6.2: schedules (contract.job.ScheduleDTO).
--
-- v1 repeated one existing job (job_id); v2 starts a new job of job_type with payload_json each time:
--   job_id       the last job it started; NULL before the first one
--   description  the name of the schedule
--   status       ACTIVE or PAUSED
--   user_id      the schedules of a deleted user are deleted too (decided with the user, 11.12.2026);
--                the jobs they have started stay (V009)
-- The foreign key has this name on every database, because V002 created the table.

ALTER TABLE schedules DROP FOREIGN KEY fk_schedules_user_id;

ALTER TABLE schedules
  MODIFY COLUMN job_id VARCHAR(36) NULL,
  ADD COLUMN job_type VARCHAR(32) NOT NULL AFTER cron_expression,
  ADD COLUMN payload_json LONGTEXT AFTER job_type,
  ADD CONSTRAINT fk_schedules_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;
