-- StackFlowServer v2, step H1.1: models and their files (contract.model.ModelDTO and ModelFileDTO).
--
-- models.user_id              owner; NULL after the user was deleted: the model stays, like signals and datasets
-- models.algorithm            was "type" in v1: id of a MerLabCore algorithm, or a ModelForge model type
-- models.origin               MERLABCORE or MODELFORGE
-- models.status               CREATED, TRAINING, READY or FAILED
-- models.version              number of the last successful training; NULL until then
-- models.metrics_json         named numbers of the last training, as a JSON object
-- model_files.version         version of the model that the file belongs to; NULL if it was not trained here
-- model_files.stored_file_id  the bytes are a stored file; when that file is deleted, the link goes with it
-- model_files.file            the bytes of v1; v2 neither reads nor writes it

ALTER TABLE models
  MODIFY user_id BIGINT NULL,
  CHANGE COLUMN type algorithm VARCHAR(100) NULL,
  ADD COLUMN origin VARCHAR(16) NOT NULL DEFAULT 'MERLABCORE' AFTER description,
  ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT 'CREATED' AFTER origin,
  ADD COLUMN version INT NULL AFTER status,
  ADD COLUMN metrics_json LONGTEXT NULL AFTER version;

ALTER TABLE model_files
  ADD COLUMN version INT NULL AFTER model_id,
  ADD COLUMN stored_file_id BIGINT NULL AFTER format,
  ADD CONSTRAINT fk_model_files_stored_file_id FOREIGN KEY (stored_file_id) REFERENCES stored_files(id)
    ON DELETE CASCADE;
