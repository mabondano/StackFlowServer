-- StackFlowServer v2, step M1.1: the times of a job with milliseconds.
--
-- With whole seconds, jobs created in the same second had no order: GET /jobs listed them by chance, and they started
-- by chance too.

ALTER TABLE job_queue
  MODIFY created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  MODIFY started_at DATETIME(3) NULL,
  MODIFY finished_at DATETIME(3) NULL;
