CREATE DATABASE IF NOT EXISTS `oj_platform`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE `oj_platform`;

CREATE TABLE IF NOT EXISTS `sys_user` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(64) NOT NULL,
  `password_hash` VARCHAR(100) NOT NULL,
  `real_name` VARCHAR(64) NOT NULL DEFAULT '',
  `student_no` VARCHAR(32) NOT NULL DEFAULT '',
  `email` VARCHAR(128) NOT NULL DEFAULT '',
  `phone` VARCHAR(32) NOT NULL DEFAULT '',
  `avatar_url` VARCHAR(255) NOT NULL DEFAULT '',
  `role` VARCHAR(32) NOT NULL DEFAULT 'STUDENT',
  `status` VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `last_login_at` DATETIME(3) NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_user_username` (`username`),
  KEY `idx_sys_user_role` (`role`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `sys_class` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `class_code` VARCHAR(32) NOT NULL,
  `name` VARCHAR(128) NOT NULL,
  `semester` VARCHAR(32) NOT NULL DEFAULT '',
  `year` SMALLINT NOT NULL DEFAULT 0,
  `teacher_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `description` TEXT NULL,
  `status` VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_class_code` (`class_code`),
  KEY `idx_sys_class_teacher` (`teacher_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `sys_class_member` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `class_id` BIGINT UNSIGNED NOT NULL,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `member_role` VARCHAR(32) NOT NULL DEFAULT 'STUDENT',
  `join_status` VARCHAR(32) NOT NULL DEFAULT 'JOINED',
  `joined_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `left_at` DATETIME(3) NULL DEFAULT NULL,
  `note` VARCHAR(255) NOT NULL DEFAULT '',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_class_member` (`class_id`, `user_id`),
  KEY `idx_class_member_user` (`user_id`),
  CONSTRAINT `fk_class_member_class` FOREIGN KEY (`class_id`) REFERENCES `sys_class` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_class_member_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `oj_problem` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `problem_code` VARCHAR(64) NOT NULL,
  `title` VARCHAR(255) NOT NULL,
  `source_type` VARCHAR(32) NOT NULL DEFAULT 'PUBLIC',
  `difficulty` VARCHAR(32) NOT NULL DEFAULT 'BEGINNER',
  `time_limit_ms` INT NOT NULL DEFAULT 1000,
  `memory_limit_mb` INT NOT NULL DEFAULT 256,
  `cpu_quota` DECIMAL(5,2) NOT NULL DEFAULT 1.00,
  `description_md` LONGTEXT NOT NULL,
  `input_desc` LONGTEXT NOT NULL,
  `output_desc` LONGTEXT NOT NULL,
  `hint_md` LONGTEXT NULL,
  `author_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `visible` TINYINT(1) NOT NULL DEFAULT 1,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_oj_problem_code` (`problem_code`),
  KEY `idx_oj_problem_author` (`author_id`),
  KEY `idx_oj_problem_visible` (`visible`, `created_at`),
  CONSTRAINT `fk_oj_problem_author` FOREIGN KEY (`author_id`) REFERENCES `sys_user` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `oj_problem_sample` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `problem_id` BIGINT UNSIGNED NOT NULL,
  `sample_order` INT NOT NULL DEFAULT 1,
  `input_text` LONGTEXT NOT NULL,
  `output_text` LONGTEXT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_oj_problem_sample` (`problem_id`, `sample_order`),
  CONSTRAINT `fk_oj_problem_sample_problem` FOREIGN KEY (`problem_id`) REFERENCES `oj_problem` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `oj_problem_testcase` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `problem_id` BIGINT UNSIGNED NOT NULL,
  `case_order` INT NOT NULL DEFAULT 1,
  `input_text` LONGTEXT NOT NULL,
  `output_text` LONGTEXT NOT NULL,
  `is_hidden` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_oj_problem_testcase` (`problem_id`, `case_order`),
  CONSTRAINT `fk_oj_problem_testcase_problem` FOREIGN KEY (`problem_id`) REFERENCES `oj_problem` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `oj_assignment` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `class_id` BIGINT UNSIGNED NOT NULL,
  `title` VARCHAR(255) NOT NULL,
  `description_md` LONGTEXT NOT NULL,
  `start_time` DATETIME(3) NULL DEFAULT NULL,
  `end_time` DATETIME(3) NULL DEFAULT NULL,
  `late_penalty_minutes` INT NOT NULL DEFAULT 0,
  `allow_rejudge` TINYINT(1) NOT NULL DEFAULT 0,
  `status` VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
  `created_by` BIGINT UNSIGNED NOT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_oj_assignment_class` (`class_id`),
  KEY `idx_oj_assignment_creator` (`created_by`),
  CONSTRAINT `fk_oj_assignment_class` FOREIGN KEY (`class_id`) REFERENCES `sys_class` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_oj_assignment_creator` FOREIGN KEY (`created_by`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `oj_assignment_problem` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `assignment_id` BIGINT UNSIGNED NOT NULL,
  `problem_id` BIGINT UNSIGNED NOT NULL,
  `score` INT NOT NULL DEFAULT 100,
  `sort_order` INT NOT NULL DEFAULT 1,
  `optional` TINYINT(1) NOT NULL DEFAULT 0,
  `note` VARCHAR(255) NOT NULL DEFAULT '',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_oj_assignment_problem` (`assignment_id`, `problem_id`),
  KEY `idx_oj_assignment_problem_sort` (`assignment_id`, `sort_order`),
  CONSTRAINT `fk_oj_assignment_problem_assignment` FOREIGN KEY (`assignment_id`) REFERENCES `oj_assignment` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_oj_assignment_problem_problem` FOREIGN KEY (`problem_id`) REFERENCES `oj_problem` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `oj_contest` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `contest_code` VARCHAR(64) NOT NULL,
  `title` VARCHAR(255) NOT NULL,
  `description_md` LONGTEXT NOT NULL,
  `start_time` DATETIME(3) NULL DEFAULT NULL,
  `end_time` DATETIME(3) NULL DEFAULT NULL,
  `freeze_at` DATETIME(3) NULL DEFAULT NULL,
  `status` VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
  `created_by` BIGINT UNSIGNED NOT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_oj_contest_code` (`contest_code`),
  KEY `idx_oj_contest_creator` (`created_by`),
  CONSTRAINT `fk_oj_contest_creator` FOREIGN KEY (`created_by`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `oj_contest_problem` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `contest_id` BIGINT UNSIGNED NOT NULL,
  `problem_id` BIGINT UNSIGNED NOT NULL,
  `score` INT NOT NULL DEFAULT 100,
  `sort_order` INT NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_oj_contest_problem` (`contest_id`, `problem_id`),
  KEY `idx_oj_contest_problem_sort` (`contest_id`, `sort_order`),
  CONSTRAINT `fk_oj_contest_problem_contest` FOREIGN KEY (`contest_id`) REFERENCES `oj_contest` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_oj_contest_problem_problem` FOREIGN KEY (`problem_id`) REFERENCES `oj_problem` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `oj_contest_member` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `contest_id` BIGINT UNSIGNED NOT NULL,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `member_role` VARCHAR(32) NOT NULL DEFAULT 'CONTESTANT',
  `joined_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `status` VARCHAR(32) NOT NULL DEFAULT 'REGISTERED',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_oj_contest_member` (`contest_id`, `user_id`),
  KEY `idx_oj_contest_member_user` (`user_id`),
  CONSTRAINT `fk_oj_contest_member_contest` FOREIGN KEY (`contest_id`) REFERENCES `oj_contest` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_oj_contest_member_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `oj_submission` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `submission_no` VARCHAR(40) NOT NULL,
  `assignment_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `contest_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `class_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `problem_id` BIGINT UNSIGNED NOT NULL,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `language` VARCHAR(32) NOT NULL,
  `code` LONGTEXT NOT NULL,
  `source_hash` CHAR(64) NOT NULL,
  `status` VARCHAR(32) NOT NULL DEFAULT 'QUEUED',
  `verdict` VARCHAR(64) NOT NULL DEFAULT 'QUEUED',
  `score` INT NOT NULL DEFAULT 0,
  `time_cost_ms` INT NULL DEFAULT NULL,
  `memory_cost_kb` INT NULL DEFAULT NULL,
  `compile_log` LONGTEXT NULL,
  `judge_log` LONGTEXT NULL,
  `judge_attempts` INT NOT NULL DEFAULT 0,
  `submitted_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `started_at` DATETIME(3) NULL DEFAULT NULL,
  `finished_at` DATETIME(3) NULL DEFAULT NULL,
  `worker_id` VARCHAR(128) NULL DEFAULT NULL,
  `client_ip` VARCHAR(64) NOT NULL DEFAULT '',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_oj_submission_no` (`submission_no`),
  KEY `idx_oj_submission_user_time` (`user_id`, `submitted_at` DESC),
  KEY `idx_oj_submission_problem_time` (`problem_id`, `submitted_at` DESC),
  KEY `idx_oj_submission_assignment_time` (`assignment_id`, `submitted_at` DESC),
  KEY `idx_oj_submission_contest_time` (`contest_id`, `submitted_at` DESC),
  CONSTRAINT `fk_oj_submission_assignment` FOREIGN KEY (`assignment_id`) REFERENCES `oj_assignment` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_oj_submission_contest` FOREIGN KEY (`contest_id`) REFERENCES `oj_contest` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_oj_submission_class` FOREIGN KEY (`class_id`) REFERENCES `sys_class` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_oj_submission_problem` FOREIGN KEY (`problem_id`) REFERENCES `oj_problem` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_oj_submission_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `oj_submission_case` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `submission_id` BIGINT UNSIGNED NOT NULL,
  `case_order` INT NOT NULL DEFAULT 1,
  `verdict` VARCHAR(64) NOT NULL,
  `expected_output` LONGTEXT NOT NULL,
  `actual_output` LONGTEXT NOT NULL,
  `time_cost_ms` INT NULL DEFAULT NULL,
  `memory_cost_kb` INT NULL DEFAULT NULL,
  `message` VARCHAR(512) NOT NULL DEFAULT '',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_oj_submission_case` (`submission_id`, `case_order`),
  CONSTRAINT `fk_oj_submission_case_submission` FOREIGN KEY (`submission_id`) REFERENCES `oj_submission` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `oj_judge_job` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `submission_id` BIGINT UNSIGNED NOT NULL,
  `status` VARCHAR(32) NOT NULL DEFAULT 'PENDING',
  `priority` INT NOT NULL DEFAULT 0,
  `worker_id` VARCHAR(128) NULL DEFAULT NULL,
  `lease_expires_at` DATETIME(3) NULL DEFAULT NULL,
  `retry_count` INT NOT NULL DEFAULT 0,
  `last_error` LONGTEXT NOT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `started_at` DATETIME(3) NULL DEFAULT NULL,
  `finished_at` DATETIME(3) NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_oj_judge_job_submission` (`submission_id`),
  KEY `idx_oj_judge_job_status_priority` (`status`, `priority` DESC, `created_at` ASC),
  KEY `idx_oj_judge_job_worker` (`worker_id`),
  CONSTRAINT `fk_oj_judge_job_submission` FOREIGN KEY (`submission_id`) REFERENCES `oj_submission` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `oj_code_plagiarism` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `assignment_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `contest_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `submission_id` BIGINT UNSIGNED NOT NULL,
  `matched_submission_id` BIGINT UNSIGNED NOT NULL,
  `similarity_percent` DECIMAL(5,2) NOT NULL DEFAULT 0.00,
  `algorithm` VARCHAR(64) NOT NULL DEFAULT 'moss',
  `report_json` JSON NULL,
  `status` VARCHAR(32) NOT NULL DEFAULT 'PENDING',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_oj_plagiarism_assignment` (`assignment_id`),
  KEY `idx_oj_plagiarism_contest` (`contest_id`),
  KEY `idx_oj_plagiarism_submission` (`submission_id`),
  CONSTRAINT `fk_oj_plagiarism_assignment` FOREIGN KEY (`assignment_id`) REFERENCES `oj_assignment` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_oj_plagiarism_contest` FOREIGN KEY (`contest_id`) REFERENCES `oj_contest` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_oj_plagiarism_submission` FOREIGN KEY (`submission_id`) REFERENCES `oj_submission` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_oj_plagiarism_matched_submission` FOREIGN KEY (`matched_submission_id`) REFERENCES `oj_submission` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `oj_score_export_job` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `class_id` BIGINT UNSIGNED NOT NULL,
  `assignment_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `contest_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `requester_id` BIGINT UNSIGNED NOT NULL,
  `file_name` VARCHAR(255) NOT NULL,
  `status` VARCHAR(32) NOT NULL DEFAULT 'PENDING',
  `download_path` VARCHAR(255) NOT NULL DEFAULT '',
  `error_message` LONGTEXT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `finished_at` DATETIME(3) NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_oj_score_export_class` (`class_id`),
  KEY `idx_oj_score_export_assignment` (`assignment_id`),
  KEY `idx_oj_score_export_contest` (`contest_id`),
  CONSTRAINT `fk_oj_score_export_class` FOREIGN KEY (`class_id`) REFERENCES `sys_class` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_oj_score_export_assignment` FOREIGN KEY (`assignment_id`) REFERENCES `oj_assignment` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_oj_score_export_contest` FOREIGN KEY (`contest_id`) REFERENCES `oj_contest` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_oj_score_export_requester` FOREIGN KEY (`requester_id`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `oj_legacy_mapping` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `legacy_system` VARCHAR(64) NOT NULL,
  `legacy_table` VARCHAR(64) NOT NULL,
  `legacy_pk` VARCHAR(64) NOT NULL,
  `target_table` VARCHAR(64) NOT NULL,
  `target_pk` BIGINT UNSIGNED NULL DEFAULT NULL,
  `batch_no` VARCHAR(64) NOT NULL,
  `import_status` VARCHAR(32) NOT NULL DEFAULT 'PENDING',
  `imported_at` DATETIME(3) NULL DEFAULT NULL,
  `remark` VARCHAR(255) NOT NULL DEFAULT '',
  PRIMARY KEY (`id`),
  KEY `idx_oj_legacy_batch` (`batch_no`),
  KEY `idx_oj_legacy_target` (`target_table`, `target_pk`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `oj_worker_heartbeat` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `worker_id` VARCHAR(128) NOT NULL,
  `worker_type` VARCHAR(32) NOT NULL,
  `hostname` VARCHAR(255) NOT NULL,
  `pid` INT NOT NULL,
  `status` VARCHAR(32) NOT NULL,
  `current_job_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `current_job_started_at` DATETIME(3) NULL DEFAULT NULL,
  `note` VARCHAR(255) NOT NULL DEFAULT '',
  `last_seen_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_oj_worker_heartbeat_worker_id` (`worker_id`),
  KEY `idx_oj_worker_heartbeat_seen` (`last_seen_at` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `sys_audit_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `actor_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `action` VARCHAR(64) NOT NULL,
  `resource_type` VARCHAR(64) NOT NULL,
  `resource_id` VARCHAR(64) NOT NULL,
  `ip_address` VARCHAR(64) NOT NULL DEFAULT '',
  `detail_json` JSON NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_sys_audit_actor` (`actor_id`),
  KEY `idx_sys_audit_resource` (`resource_type`, `resource_id`),
  CONSTRAINT `fk_sys_audit_actor` FOREIGN KEY (`actor_id`) REFERENCES `sys_user` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `sys_config` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `config_key` VARCHAR(128) NOT NULL,
  `config_value` LONGTEXT NOT NULL,
  `config_type` VARCHAR(32) NOT NULL DEFAULT 'TEXT',
  `note` VARCHAR(255) NOT NULL DEFAULT '',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

