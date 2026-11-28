USE `oj_platform`;

ALTER TABLE `oj_submission`
  ADD COLUMN `execution_time` INT NULL DEFAULT NULL AFTER `score`,
  ADD COLUMN `memory_used` INT NULL DEFAULT NULL AFTER `execution_time`,
  ADD COLUMN `compile_error_message` TEXT NULL AFTER `memory_used`,
  ADD COLUMN `runtime_error_message` TEXT NULL AFTER `compile_error_message`,
  ADD COLUMN `test_case_results` JSON NULL AFTER `runtime_error_message`;

UPDATE `oj_submission`
SET
  `execution_time` = COALESCE(`execution_time`, `time_cost_ms`),
  `memory_used` = COALESCE(`memory_used`, `memory_cost_kb`),
  `compile_error_message` = COALESCE(`compile_error_message`, `compile_log`),
  `runtime_error_message` = COALESCE(`runtime_error_message`, `judge_log`),
  `test_case_results` = COALESCE(`test_case_results`, JSON_ARRAY());

UPDATE `oj_submission`
SET `status` = CASE
  WHEN `status` IN ('QUEUED', 'Queued', 'PENDING') THEN 'PENDING'
  WHEN `status` IN ('RUNNING', 'Running', 'JUDGING') THEN 'JUDGING'
  WHEN `status` = 'DONE' AND `verdict` IN ('ACCEPTED', 'Accepted') THEN 'ACCEPTED'
  WHEN `status` = 'DONE' AND `verdict` IN ('WRONG_ANSWER', 'Wrong Answer') THEN 'WRONG_ANSWER'
  WHEN `status` = 'DONE' AND `verdict` IN ('TIME_LIMIT_EXCEEDED', 'Time Limit Exceeded') THEN 'TIME_LIMIT_EXCEEDED'
  WHEN `status` = 'DONE' AND `verdict` IN ('MEMORY_LIMIT_EXCEEDED', 'Memory Limit Exceeded') THEN 'MEMORY_LIMIT_EXCEEDED'
  WHEN `status` = 'DONE' AND `verdict` IN ('RUNTIME_ERROR', 'Runtime Error') THEN 'RUNTIME_ERROR'
  WHEN `status` = 'DONE' AND `verdict` IN ('COMPILE_ERROR', 'Compile Error', 'COMPILATION_ERROR') THEN 'COMPILATION_ERROR'
  WHEN `status` = 'DONE' AND `verdict` IN ('PRESENTATION_ERROR', 'Presentation Error') THEN 'PRESENTATION_ERROR'
  WHEN `status` = 'DONE' AND `verdict` IN ('SYSTEM_ERROR', 'System Error') THEN 'SYSTEM_ERROR'
  ELSE `status`
END;

ALTER TABLE `oj_submission`
  MODIFY COLUMN `status` ENUM(
    'PENDING',
    'JUDGING',
    'ACCEPTED',
    'WRONG_ANSWER',
    'TIME_LIMIT_EXCEEDED',
    'MEMORY_LIMIT_EXCEEDED',
    'RUNTIME_ERROR',
    'COMPILATION_ERROR',
    'PRESENTATION_ERROR',
    'SYSTEM_ERROR'
  ) NOT NULL DEFAULT 'PENDING';
