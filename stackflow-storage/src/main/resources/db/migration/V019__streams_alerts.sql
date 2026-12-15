-- StackFlowServer v2, step I1.1: streams, the results of their windows, alert rules and alerts (DA-019).
--
--   streams         points come in, are cut into windows, and each window runs a pipeline of a project. next_window and
--                   next_position go on after a restart. They go with their project and with their creator.
--   stream_results  one row for each window, kept retention_days
--   alert_rules     stream_id NULL: a value of the server (group K)
--   alert_events    copies what the rule said; rule_id and stream_id are plain values, because both may be deleted

CREATE TABLE streams (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(150) NOT NULL,
  description VARCHAR(4000) NULL,
  source_type VARCHAR(16) NOT NULL,
  window_type VARCHAR(16) NOT NULL,
  window_unit VARCHAR(16) NOT NULL,
  window_size BIGINT NOT NULL,
  window_slide BIGINT NOT NULL,
  project_id BIGINT NOT NULL,
  pipeline_version INT NOT NULL,
  config_json LONGTEXT NULL,
  retention_days INT NOT NULL,
  state VARCHAR(16) NOT NULL,
  error_message VARCHAR(1024) NULL,
  next_window BIGINT NOT NULL DEFAULT 0,
  next_position BIGINT NOT NULL DEFAULT 0,
  dropped_points BIGINT NOT NULL DEFAULT 0,
  creator_id BIGINT NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_streams_state (state),
  CONSTRAINT fk_streams_project_id FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
  CONSTRAINT fk_streams_creator_id FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE stream_results (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  stream_id BIGINT NOT NULL,
  window_index BIGINT NOT NULL,
  window_start BIGINT NOT NULL,
  window_end BIGINT NOT NULL,
  point_count INT NOT NULL,
  outputs_json LONGTEXT NULL,
  metrics_json LONGTEXT NULL,
  error_code VARCHAR(64) NULL,
  error_message VARCHAR(1024) NULL,
  produced_at DATETIME(3) NOT NULL,
  INDEX idx_stream_results_produced_at (produced_at),
  CONSTRAINT uq_stream_results_window UNIQUE (stream_id, window_index),
  CONSTRAINT fk_stream_results_stream_id FOREIGN KEY (stream_id) REFERENCES streams(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE alert_rules (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(150) NOT NULL,
  stream_id BIGINT NULL,
  metric VARCHAR(100) NOT NULL,
  rule_condition VARCHAR(8) NOT NULL,
  threshold DOUBLE NOT NULL,
  severity VARCHAR(16) NOT NULL,
  cooldown_seconds INT NOT NULL,
  enabled BOOLEAN NOT NULL,
  creator_id BIGINT NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_alert_rules_stream_id FOREIGN KEY (stream_id) REFERENCES streams(id) ON DELETE CASCADE,
  CONSTRAINT fk_alert_rules_creator_id FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE alert_events (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  rule_id BIGINT NOT NULL,
  rule_name VARCHAR(150) NOT NULL,
  stream_id BIGINT NULL,
  window_index BIGINT NULL,
  metric VARCHAR(100) NOT NULL,
  rule_condition VARCHAR(8) NOT NULL,
  threshold DOUBLE NOT NULL,
  metric_value DOUBLE NOT NULL,
  severity VARCHAR(16) NOT NULL,
  message VARCHAR(500) NULL,
  state VARCHAR(16) NOT NULL,
  triggered_at DATETIME(3) NOT NULL,
  acknowledged_by BIGINT NULL,
  acknowledged_at DATETIME(3) NULL,
  INDEX idx_alert_events_user_state (user_id, state, triggered_at),
  INDEX idx_alert_events_rule_id (rule_id),
  CONSTRAINT fk_alert_events_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_alert_events_acknowledged_by FOREIGN KEY (acknowledged_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
