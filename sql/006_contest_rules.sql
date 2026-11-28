USE `oj_platform`;

ALTER TABLE `oj_contest`
  ADD COLUMN `contest_type` VARCHAR(16) NOT NULL DEFAULT 'ACM' AFTER `freeze_at`;

UPDATE `oj_contest`
SET `contest_type` = 'ACM'
WHERE `contest_type` IS NULL OR `contest_type` = '';
