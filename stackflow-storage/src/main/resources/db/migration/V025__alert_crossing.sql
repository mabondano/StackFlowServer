-- StackFlowServer v2, step UC1.4: the conditions CROSS_UP and CROSS_DOWN (DA-028) need more than 8 letters.

ALTER TABLE alert_rules MODIFY rule_condition VARCHAR(16) NOT NULL;
ALTER TABLE alert_events MODIFY rule_condition VARCHAR(16) NOT NULL;
