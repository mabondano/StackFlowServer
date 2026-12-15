-- StackFlowServer v2, step GSM10.1: what a use case runs (DA-016, design/DISENO_GSM.md section 7).
--
--   config_json   named values for the steps
--   steps_json    the steps in the order in which they run. They name scenarios and projects without a foreign key: these
--                 may be deleted, and the server then says that the step is not ready
--   output_step   name of the step whose result is the result of the use case; NULL for the last one
--
-- The use cases that are already there have no steps, so they are drafts. Nothing else changes for them.

ALTER TABLE use_cases
  ADD COLUMN config_json LONGTEXT NULL AFTER operations_json,
  ADD COLUMN steps_json LONGTEXT NULL AFTER config_json,
  ADD COLUMN output_step VARCHAR(100) NULL AFTER steps_json;
