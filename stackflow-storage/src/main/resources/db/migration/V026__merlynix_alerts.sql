-- StackFlowServer v2, step N2.2: an alert of a Merlynix program has no rule behind it, only its program, a signal and a text.

ALTER TABLE alert_events
  MODIFY rule_id BIGINT NULL,
  MODIFY metric VARCHAR(100) NULL,
  MODIFY rule_condition VARCHAR(16) NULL,
  MODIFY threshold DOUBLE NULL,
  MODIFY metric_value DOUBLE NULL;
