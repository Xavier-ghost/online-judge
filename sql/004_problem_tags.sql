USE `oj_platform`;

ALTER TABLE `oj_problem`
  ADD COLUMN `tags_json` JSON NULL AFTER `hint_md`;

UPDATE `oj_problem`
SET `tags_json` = COALESCE(`tags_json`, JSON_ARRAY());
