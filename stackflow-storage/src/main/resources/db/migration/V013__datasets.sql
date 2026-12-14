-- StackFlowServer v2, step F2.2: datasets with owner and rows (decision of the user, 14.12.2026: "Tabla nueva").
--
-- datasets.user_id       owner; NULL after the user was deleted, or for a dataset of a job without user
-- datasets.columns_json  the names of the columns, in order, as a JSON array
-- datasets.row_count     number of rows
-- datasets.format        CSV, OHLCV_CSV, JSON or HDF5 if it was imported from a file; otherwise NULL
-- datasets.origin        IMPORT, DB or JOB
-- dataset_data           the rows in blocks, like signal_data: format DOUBLE_LE, row after row, 8 bytes per value,
--                        at most 65536 values per block and only whole rows, in the order of id

ALTER TABLE datasets
  ADD COLUMN user_id BIGINT NULL AFTER id,
  ADD COLUMN columns_json LONGTEXT NULL AFTER metadata,
  ADD COLUMN row_count BIGINT NOT NULL DEFAULT 0 AFTER columns_json,
  ADD COLUMN format VARCHAR(16) NULL AFTER row_count,
  ADD COLUMN origin VARCHAR(16) NOT NULL DEFAULT 'JOB' AFTER format,
  ADD CONSTRAINT fk_datasets_user_id FOREIGN KEY (user_id) REFERENCES users(id);

CREATE TABLE dataset_data (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  dataset_id BIGINT NOT NULL,
  format VARCHAR(50) NOT NULL,
  data LONGBLOB NOT NULL,
  CONSTRAINT fk_dataset_data_dataset_id FOREIGN KEY (dataset_id) REFERENCES datasets(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
