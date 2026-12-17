-- StackFlowServer v2, step N2.3: saved Merlynix programs. Their name is unique, because their functions are operations
-- such as averages.smooth (N2.4). signature_json says what a program needs and gives, so that nobody has to read the code.

CREATE TABLE merlynix_programs (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(500) NULL,
  code LONGTEXT NOT NULL,
  signature_json LONGTEXT NOT NULL,
  creator_id BIGINT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  CONSTRAINT uk_merlynix_programs_name UNIQUE (name),
  CONSTRAINT fk_merlynix_programs_creator_id FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
