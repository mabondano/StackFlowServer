-- StackFlowServer v2, step D2.1: counter of the events of a job.
--
-- The sequence of a new event is taken from here with one atomic UPDATE, so two threads that report progress of the same
-- job never get the same number (ROADMAP D2.1 and D2.2).

ALTER TABLE job_queue ADD COLUMN event_seq BIGINT NOT NULL DEFAULT 0 AFTER version;
