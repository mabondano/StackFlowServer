-- G5.1 (DA-018): old versions of scenarios and use cases, kept before each change.
-- Pipelines have versions of their own (pipelines), and results stay in the runs and jobs.
CREATE TABLE archives (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  scenario_id BIGINT NULL,
  use_case_id BIGINT NULL,
  version INT NOT NULL,
  description VARCHAR(500) NULL,
  content LONGTEXT NOT NULL,
  size_bytes BIGINT NOT NULL,
  user_id BIGINT NULL,
  created_at DATETIME NOT NULL,
  CONSTRAINT uq_archives_scenario_version UNIQUE (scenario_id, version),
  CONSTRAINT uq_archives_use_case_version UNIQUE (use_case_id, version),
  CONSTRAINT ck_archives_one_object CHECK ((scenario_id IS NULL) <> (use_case_id IS NULL)),
  CONSTRAINT fk_archives_scenario_id FOREIGN KEY (scenario_id) REFERENCES scenarios(id) ON DELETE CASCADE,
  CONSTRAINT fk_archives_use_case_id FOREIGN KEY (use_case_id) REFERENCES use_cases(id) ON DELETE CASCADE,
  CONSTRAINT fk_archives_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
