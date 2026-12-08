-- StackFlowServer v2, step C1.5: metadata of stored files (DISENO_REVISION_3 §6, StoredFile; contract
-- contract.file.StoredFileDTO).
--
-- The bytes live on disk under stackflow.storage.dir; the database never stores large files, only this metadata.
-- Columns: the fields of StoredFile (id, fileName, mediaType, sizeBytes, sha256, origin), createdAt of the
-- contract, and the owner of FileStorageServiceBean.store(..., owner). origin is UPLOAD, EXPORT or JOB.
-- owner_id is optional: a file written by a job may have no user. sha256 is indexed to find duplicates.

CREATE TABLE stored_files (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  file_name VARCHAR(255) NOT NULL,
  media_type VARCHAR(255) NOT NULL,
  size_bytes BIGINT NOT NULL,
  sha256 CHAR(64) NOT NULL,
  origin VARCHAR(16) NOT NULL,
  owner_id BIGINT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_stored_files_owner_id FOREIGN KEY (owner_id) REFERENCES users(id),
  INDEX idx_stored_files_sha256 (sha256)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
