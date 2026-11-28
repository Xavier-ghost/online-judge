USE `oj_platform`;

CREATE TABLE IF NOT EXISTS `oj_problem_solution` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `problem_id` BIGINT UNSIGNED NOT NULL,
  `contest_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `title` VARCHAR(255) NOT NULL,
  `content_md` LONGTEXT NOT NULL,
  `source_code` LONGTEXT NULL,
  `language` VARCHAR(32) NOT NULL DEFAULT '',
  `official` TINYINT(1) NOT NULL DEFAULT 0,
  `visible` TINYINT(1) NOT NULL DEFAULT 1,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_oj_problem_solution_problem` (`problem_id`, `official`, `created_at` DESC),
  KEY `idx_oj_problem_solution_contest` (`contest_id`, `created_at` DESC),
  KEY `idx_oj_problem_solution_user` (`user_id`),
  CONSTRAINT `fk_oj_problem_solution_problem` FOREIGN KEY (`problem_id`) REFERENCES `oj_problem` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_oj_problem_solution_contest` FOREIGN KEY (`contest_id`) REFERENCES `oj_contest` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_oj_problem_solution_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `oj_problem_solution_comment` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `solution_id` BIGINT UNSIGNED NOT NULL,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `content_md` LONGTEXT NOT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_oj_problem_solution_comment_solution` (`solution_id`, `created_at`),
  KEY `idx_oj_problem_solution_comment_user` (`user_id`),
  CONSTRAINT `fk_oj_problem_solution_comment_solution` FOREIGN KEY (`solution_id`) REFERENCES `oj_problem_solution` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_oj_problem_solution_comment_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `oj_contest_announcement` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `contest_id` BIGINT UNSIGNED NOT NULL,
  `title` VARCHAR(255) NOT NULL,
  `content_md` LONGTEXT NOT NULL,
  `pinned` TINYINT(1) NOT NULL DEFAULT 0,
  `visible` TINYINT(1) NOT NULL DEFAULT 1,
  `published_by` BIGINT UNSIGNED NOT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_oj_contest_announcement_contest` (`contest_id`, `pinned`, `created_at` DESC),
  KEY `idx_oj_contest_announcement_publisher` (`published_by`),
  CONSTRAINT `fk_oj_contest_announcement_contest` FOREIGN KEY (`contest_id`) REFERENCES `oj_contest` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_oj_contest_announcement_publisher` FOREIGN KEY (`published_by`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
