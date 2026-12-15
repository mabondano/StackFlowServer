-- StackFlowServer v2, step GSM11.1: the runs of the use cases (DA-016, design/DISENO_GSM.md section 7).
--
--   use_case_runs       one run, with a copy of the configuration; it goes with its use case, not with the user who ran it
--   use_case_run_steps  one row for each step, from the beginning: a copy of the step, its state and what came out.
--                       scenario_run_id is a plain value: the scenario, and its runs, may be deleted

CREATE TABLE use_case_runs (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  use_case_id BIGINT NOT NULL,
  job_id VARCHAR(36) NULL,
  user_id BIGINT NULL,
  status VARCHAR(16) NOT NULL,
  config_json LONGTEXT NULL,
  output_step VARCHAR(100) NULL,
  error_code VARCHAR(64) NULL,
  error_message VARCHAR(1024) NULL,
  started_at DATETIME NOT NULL,
  finished_at DATETIME NULL,
  INDEX idx_use_case_runs_job_id (job_id),
  CONSTRAINT fk_use_case_runs_use_case_id FOREIGN KEY (use_case_id) REFERENCES use_cases(id) ON DELETE CASCADE,
  CONSTRAINT fk_use_case_runs_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE use_case_run_steps (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  run_id BIGINT NOT NULL,
  position INT NOT NULL,
  name VARCHAR(100) NOT NULL,
  step_json LONGTEXT NOT NULL,
  status VARCHAR(16) NOT NULL,
  scenario_run_id BIGINT NULL,
  outputs_json LONGTEXT NULL,
  metrics_json LONGTEXT NULL,
  saved_json LONGTEXT NULL,
  comparison_json LONGTEXT NULL,
  error_code VARCHAR(64) NULL,
  error_message VARCHAR(1024) NULL,
  started_at DATETIME NULL,
  finished_at DATETIME NULL,
  CONSTRAINT uq_use_case_run_steps_position UNIQUE (run_id, position),
  CONSTRAINT fk_use_case_run_steps_run_id FOREIGN KEY (run_id) REFERENCES use_case_runs(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
