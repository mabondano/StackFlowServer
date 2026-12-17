-- StackFlowServer v2, step L1.2: plugins (contract.plugin.PluginDTO, DA-026).
--
-- plugins.name      from the manifest of the jar; unique
-- plugins.kinds     OPERATION and IMPORTER, separated by spaces
-- plugins.provides  tokens and formats it added when it was last loaded, separated by spaces
-- plugins.sha256    the approved jar: it is in stackflow.plugins.dir as <sha256>.jar, and another one is never loaded
-- plugins.state     REGISTERED, ENABLED, DISABLED or FAILED
-- plugins.message   why it failed

CREATE TABLE plugins (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  version VARCHAR(50) NULL,
  kinds VARCHAR(50) NOT NULL,
  provides TEXT NOT NULL,
  file_name VARCHAR(255) NOT NULL,
  sha256 CHAR(64) NOT NULL,
  state VARCHAR(16) NOT NULL,
  message VARCHAR(500) NULL,
  registered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_plugins_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
