-- StackFlowServer v2, step GSM1.5: pipelines, scenarios, workspaces and use cases (DA-015, design/DISENO_GSM.md).
--
-- Pipelines: the four tables of v1 keep their rows under the name v1_... (P6): v1 had pipelines of a user, not of a
-- project, and its versions held results instead of steps. The server does not read them. The new tables:
--   pipelines          at most one per project; current_version is the version in use
--   pipeline_versions  a version never changes; created_by is NULL after that user was deleted
--   pipeline_steps     the steps of one version, in step_order from 0
--
-- Scenarios: the tables of v1 grow and keep their rows. A scenario of v1 has no project, so it is a draft.
--   scenarios.creator_id        NULL after the user was deleted, if the scenario belongs to a project (P2)
--   scenarios.project_id        NULL: no program yet, or the project was deleted (P1)
--   scenarios.golden_run_id     reference run; no foreign key, because the runs already point to the scenario
--   scenario_entities.position  order on the stack, from 0
--   scenario_runs.job_id, project_id   plain values: a run stays readable without its job or its project
--   scenario_runs.result        text of v1; v2 writes the *_json columns
--
-- Workspaces and use cases are personal, so they go with their user. What they open or use (object_type, object_id) has
-- no foreign key: it may be deleted, and the server then says that it is not available.

-- 1. The foreign keys of v1 that change. In a database that comes from v1, MariaDB chose their names: look them up.
SET @fk = (SELECT MAX(constraint_name) FROM information_schema.key_column_usage
  WHERE table_schema = DATABASE() AND table_name = 'pipelines' AND column_name = 'user_id'
    AND referenced_table_name = 'users');
SET @drop_fk = IF(@fk IS NULL, 'DO 0', CONCAT('ALTER TABLE pipelines DROP FOREIGN KEY `', @fk, '`'));
PREPARE drop_fk FROM @drop_fk;
EXECUTE drop_fk;
DEALLOCATE PREPARE drop_fk;

SET @fk = (SELECT MAX(constraint_name) FROM information_schema.key_column_usage
  WHERE table_schema = DATABASE() AND table_name = 'scenarios' AND column_name = 'creator_id'
    AND referenced_table_name = 'users');
SET @drop_fk = IF(@fk IS NULL, 'DO 0', CONCAT('ALTER TABLE scenarios DROP FOREIGN KEY `', @fk, '`'));
PREPARE drop_fk FROM @drop_fk;
EXECUTE drop_fk;
DEALLOCATE PREPARE drop_fk;

SET @fk = (SELECT MAX(constraint_name) FROM information_schema.key_column_usage
  WHERE table_schema = DATABASE() AND table_name = 'scenario_entities' AND column_name = 'scenario_id'
    AND referenced_table_name = 'scenarios');
SET @drop_fk = IF(@fk IS NULL, 'DO 0', CONCAT('ALTER TABLE scenario_entities DROP FOREIGN KEY `', @fk, '`'));
PREPARE drop_fk FROM @drop_fk;
EXECUTE drop_fk;
DEALLOCATE PREPARE drop_fk;

SET @fk = (SELECT MAX(constraint_name) FROM information_schema.key_column_usage
  WHERE table_schema = DATABASE() AND table_name = 'scenario_runs' AND column_name = 'scenario_id'
    AND referenced_table_name = 'scenarios');
SET @drop_fk = IF(@fk IS NULL, 'DO 0', CONCAT('ALTER TABLE scenario_runs DROP FOREIGN KEY `', @fk, '`'));
PREPARE drop_fk FROM @drop_fk;
EXECUTE drop_fk;
DEALLOCATE PREPARE drop_fk;

SET @fk = (SELECT MAX(constraint_name) FROM information_schema.key_column_usage
  WHERE table_schema = DATABASE() AND table_name = 'scenario_runs' AND column_name = 'user_id'
    AND referenced_table_name = 'users');
SET @drop_fk = IF(@fk IS NULL, 'DO 0', CONCAT('ALTER TABLE scenario_runs DROP FOREIGN KEY `', @fk, '`'));
PREPARE drop_fk FROM @drop_fk;
EXECUTE drop_fk;
DEALLOCATE PREPARE drop_fk;

-- 2. Pipelines. v1_pipelines keeps user_id as a plain number, so an old row never keeps a user from being deleted.
RENAME TABLE
  pipeline_current_version TO v1_pipeline_current_version,
  pipeline_versions TO v1_pipeline_versions,
  pipeline_steps TO v1_pipeline_steps,
  pipelines TO v1_pipelines;

CREATE TABLE pipelines (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  project_id BIGINT NOT NULL,
  current_version INT NOT NULL,
  CONSTRAINT uk_pipelines_project_id UNIQUE (project_id),
  CONSTRAINT fk_pipelines_project_id FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- fk_pipeline_versions_pipeline_id and fk_pipeline_steps_pipeline_id are still the names of the v1_ tables
CREATE TABLE pipeline_versions (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  pipeline_id BIGINT NOT NULL,
  version_number INT NOT NULL,
  created_by BIGINT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uk_pipeline_versions_number UNIQUE (pipeline_id, version_number),
  CONSTRAINT fk_pipeline_versions_pipeline FOREIGN KEY (pipeline_id) REFERENCES pipelines(id) ON DELETE CASCADE,
  CONSTRAINT fk_pipeline_versions_created_by FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE pipeline_steps (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  version_id BIGINT NOT NULL,
  step_order INT NOT NULL,
  kind VARCHAR(16) NOT NULL,
  operation VARCHAR(100) NOT NULL,
  params_json LONGTEXT NULL,
  CONSTRAINT uk_pipeline_steps_order UNIQUE (version_id, step_order),
  CONSTRAINT fk_pipeline_steps_version_id FOREIGN KEY (version_id) REFERENCES pipeline_versions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Scenarios
ALTER TABLE scenarios
  MODIFY creator_id BIGINT NULL,
  ADD COLUMN project_id BIGINT NULL AFTER creator_id,
  ADD COLUMN pipeline_version INT NULL AFTER project_id,
  ADD COLUMN stack_json LONGTEXT NULL AFTER config,
  ADD COLUMN golden_run_id BIGINT NULL AFTER stack_json,
  ADD COLUMN updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP AFTER created_at;

-- As in V006: an unknown creation time becomes the time of this migration
UPDATE scenarios SET created_at = CURRENT_TIMESTAMP WHERE created_at IS NULL;
UPDATE scenarios SET updated_at = created_at;

ALTER TABLE scenarios
  ADD CONSTRAINT fk_scenarios_creator_id FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE SET NULL,
  ADD CONSTRAINT fk_scenarios_project_id FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE SET NULL;

ALTER TABLE scenario_entities
  ADD COLUMN position INT NOT NULL DEFAULT 0 AFTER scenario_id,
  ADD INDEX idx_scenario_entities_entity (entity_type, entity_id);

UPDATE scenario_entities e
  JOIN (SELECT id, ROW_NUMBER() OVER (PARTITION BY scenario_id ORDER BY id) - 1 AS n FROM scenario_entities) o
    ON o.id = e.id
  SET e.position = o.n, e.entity_type = UPPER(e.entity_type);

ALTER TABLE scenario_entities
  ADD CONSTRAINT fk_scenario_entities_scenario_id FOREIGN KEY (scenario_id) REFERENCES scenarios(id) ON DELETE CASCADE;

-- 4. Runs. v1 wrote its states freely; one that v2 does not know, or that never ended, becomes FAILED.
UPDATE scenario_runs SET status = CASE
  WHEN UPPER(status) IN ('COMPLETED', 'SUCCESS', 'DONE', 'FINISHED') THEN 'COMPLETED'
  WHEN UPPER(status) IN ('CANCELLED', 'CANCELED') THEN 'CANCELLED'
  ELSE 'FAILED' END;

ALTER TABLE scenario_runs
  MODIFY status VARCHAR(16) NOT NULL,
  ADD COLUMN job_id VARCHAR(36) NULL AFTER scenario_id,
  ADD COLUMN project_id BIGINT NULL AFTER user_id,
  ADD COLUMN pipeline_version INT NULL AFTER project_id,
  ADD COLUMN revision VARCHAR(8) NULL AFTER pipeline_version,
  ADD COLUMN steps_json LONGTEXT NULL AFTER result,
  ADD COLUMN config_json LONGTEXT NULL AFTER steps_json,
  ADD COLUMN data_json LONGTEXT NULL AFTER config_json,
  ADD COLUMN outputs_json LONGTEXT NULL AFTER data_json,
  ADD COLUMN metrics_json LONGTEXT NULL AFTER outputs_json,
  ADD COLUMN error_code VARCHAR(64) NULL AFTER metrics_json,
  ADD COLUMN error_message VARCHAR(1024) NULL AFTER error_code,
  ADD INDEX idx_scenario_runs_job_id (job_id),
  ADD CONSTRAINT fk_scenario_runs_scenario_id FOREIGN KEY (scenario_id) REFERENCES scenarios(id) ON DELETE CASCADE,
  ADD CONSTRAINT fk_scenario_runs_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL;

-- 5. Workspaces
CREATE TABLE workspaces (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  name VARCHAR(150) NOT NULL,
  object_type VARCHAR(16) NOT NULL,
  object_id BIGINT NOT NULL,
  ui_state_json LONGTEXT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_workspaces_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Use cases of MerLabCore; those of PegasusRAG are not in this database
CREATE TABLE use_cases (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  name VARCHAR(150) NOT NULL,
  description TEXT NULL,
  operations_json LONGTEXT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_use_cases_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE use_case_references (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  use_case_id BIGINT NOT NULL,
  position INT NOT NULL,
  object_type VARCHAR(16) NOT NULL,
  object_id BIGINT NOT NULL,
  role VARCHAR(100) NULL,
  CONSTRAINT fk_use_case_references_use_case_id FOREIGN KEY (use_case_id) REFERENCES use_cases(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
