USE `oj_platform`;

CREATE TABLE IF NOT EXISTS `oj_problem_favorite` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `problem_id` BIGINT UNSIGNED NOT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_oj_problem_favorite` (`user_id`, `problem_id`),
  KEY `idx_oj_problem_favorite_user` (`user_id`, `created_at` DESC),
  KEY `idx_oj_problem_favorite_problem` (`problem_id`),
  CONSTRAINT `fk_oj_problem_favorite_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_oj_problem_favorite_problem` FOREIGN KEY (`problem_id`) REFERENCES `oj_problem` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
