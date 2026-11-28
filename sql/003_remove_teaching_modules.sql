USE `oj_platform`;

ALTER TABLE `oj_submission`
  DROP FOREIGN KEY `fk_oj_submission_assignment`,
  DROP FOREIGN KEY `fk_oj_submission_class`;

DROP INDEX `idx_oj_submission_assignment_time` ON `oj_submission`;

ALTER TABLE `oj_submission`
  DROP COLUMN `assignment_id`,
  DROP COLUMN `class_id`;

DROP TABLE IF EXISTS `oj_score_export_job`;
DROP TABLE IF EXISTS `oj_code_plagiarism`;
DROP TABLE IF EXISTS `oj_assignment_problem`;
DROP TABLE IF EXISTS `oj_assignment`;
DROP TABLE IF EXISTS `sys_class_member`;
DROP TABLE IF EXISTS `sys_class`;
DROP TABLE IF EXISTS `oj_legacy_mapping`;
