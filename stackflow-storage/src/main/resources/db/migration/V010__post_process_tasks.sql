-- StackFlowServer v2, step D6.1: follow-up jobs (contract.job.PostProcessTaskDTO).
--
-- The table of v1 knew neither when a task starts nor what it started:
--   on_status       final state of the parent job that starts the task
--   started_job_id  the follow-up job, once it is started
-- type is the type of the follow-up job, params its payload, status is WAITING, STARTED or SKIPPED.

ALTER TABLE post_process_tasks
  ADD COLUMN on_status VARCHAR(16) NOT NULL DEFAULT 'COMPLETED' AFTER params,
  ADD COLUMN started_job_id VARCHAR(36) NULL AFTER on_status,
  ADD CONSTRAINT fk_post_process_tasks_started_job_id FOREIGN KEY (started_job_id) REFERENCES job_queue(id);
