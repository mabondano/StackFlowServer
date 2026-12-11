-- StackFlowServer v2, step E5.15: signals stored by the RPN operation "save".
--
-- signals.length     number of values
-- signals.meta_json  what the stack knows about the signal, such as unit or title
-- signal_data        one row for each 65536 values: format DOUBLE_LE, 8 bytes per value, in the order of id

ALTER TABLE signals
  ADD COLUMN length BIGINT NOT NULL DEFAULT 0 AFTER description,
  ADD COLUMN meta_json LONGTEXT AFTER length;
