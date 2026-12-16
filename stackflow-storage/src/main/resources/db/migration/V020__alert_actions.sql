-- StackFlowServer v2, step I3.3: what an alert starts (DA-020).
--
--   alert_rules   trigger_signal BUY, SELL or REVIEW: only a word, never an order. Without its scenario or use case the
--                 rule stays and only tells.
--   alert_events  the jobs it has started, or why it could not

ALTER TABLE alert_rules
  ADD COLUMN trigger_signal VARCHAR(8) NULL,
  ADD COLUMN scenario_id BIGINT NULL,
  ADD COLUMN use_case_id BIGINT NULL,
  ADD CONSTRAINT fk_alert_rules_scenario_id FOREIGN KEY (scenario_id) REFERENCES scenarios(id) ON DELETE SET NULL,
  ADD CONSTRAINT fk_alert_rules_use_case_id FOREIGN KEY (use_case_id) REFERENCES use_cases(id) ON DELETE SET NULL;

ALTER TABLE alert_events
  ADD COLUMN trigger_signal VARCHAR(8) NULL,
  ADD COLUMN scenario_job_id VARCHAR(36) NULL,
  ADD COLUMN use_case_job_id VARCHAR(36) NULL,
  ADD COLUMN action_error VARCHAR(1000) NULL;
