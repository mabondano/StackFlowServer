-- StackFlowServer v2, step C1.4: security data (DISENO_REST_UNIFICADO Annex A.2 and A.5, DISENO_REVISION_3 §13).
--
-- api_keys (new): API keys of the users, for machines (header X-API-Key). Only the SHA-256 hash of the secret is
-- stored (64 hex characters); the secret is shown once at creation. The columns follow the contract
-- (contract.auth.ApiKeyDTO): name, prefix, created_at, expires_at, last_used_at.
-- roles: the four roles of Annex A.5. INSERT IGNORE: a role that already exists (stackflowdb has the v1 rows)
-- is left as it is.

CREATE TABLE api_keys (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  name VARCHAR(100) NOT NULL,
  prefix VARCHAR(16) NOT NULL,
  key_hash CHAR(64) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  expires_at DATETIME NULL,
  last_used_at DATETIME NULL,
  CONSTRAINT uk_api_keys_key_hash UNIQUE (key_hash),
  CONSTRAINT fk_api_keys_user_id FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO roles (name, description) VALUES
  ('VIEWER', 'Reads catalogs, signals, results, alerts and own settings'),
  ('ANALYST', 'VIEWER plus creating and running: ML, RAG, pipelines, scenarios, streams, models, scripts'),
  ('AUDITOR', 'VIEWER plus history, run logs, RAG conversations and audit'),
  ('ADMIN', 'Everything, including administration: users, roles, config, plugins, metrics');
