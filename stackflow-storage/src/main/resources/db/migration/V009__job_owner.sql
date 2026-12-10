-- StackFlowServer v2, after step D2.1: the jobs outlive the user who created them (decided with the user, 10.12.2026).
--
-- When a user is deleted, created_by of its jobs becomes NULL; the jobs and their results stay.
-- The foreign key has this name on every database, because V002 created the table.

ALTER TABLE job_queue DROP FOREIGN KEY fk_job_queue_created_by;

ALTER TABLE job_queue
  ADD CONSTRAINT fk_job_queue_created_by FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL;
