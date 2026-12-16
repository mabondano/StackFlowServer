-- StackFlowServer v2, step I4.1: the settings of a source that feeds a stream by itself, such as the symbol of an
-- exchange. NULL if somebody sends the points.

ALTER TABLE streams ADD COLUMN source_json LONGTEXT NULL AFTER source_type;
