-- =====================================================================
-- JobGuard AI - Job Scraping, Deduplication & Real-Time Sync Migration
-- Database: jobguard_ai
-- =====================================================================

USE `jobguard_ai`;

-- 1. Enhance jobs table with scraping, normalization and deduplication metadata
ALTER TABLE `jobs`
  ADD COLUMN IF NOT EXISTS `company_website` VARCHAR(255) DEFAULT NULL AFTER `company_name`,
  ADD COLUMN IF NOT EXISTS `work_mode` VARCHAR(50) DEFAULT 'Remote' AFTER `location`,
  ADD COLUMN IF NOT EXISTS `education_requirement` VARCHAR(150) DEFAULT NULL AFTER `experience`,
  ADD COLUMN IF NOT EXISTS `experience_requirement` VARCHAR(100) DEFAULT NULL AFTER `education_requirement`,
  ADD COLUMN IF NOT EXISTS `salary_min` INT DEFAULT NULL AFTER `salary`,
  ADD COLUMN IF NOT EXISTS `salary_max` INT DEFAULT NULL AFTER `salary_min`,
  ADD COLUMN IF NOT EXISTS `salary_currency` VARCHAR(10) DEFAULT 'USD' AFTER `salary_max`,
  ADD COLUMN IF NOT EXISTS `soft_skills` TEXT DEFAULT NULL AFTER `skills`,
  ADD COLUMN IF NOT EXISTS `posted_date` VARCHAR(50) DEFAULT NULL AFTER `deadline`,
  ADD COLUMN IF NOT EXISTS `source_name` VARCHAR(100) DEFAULT 'Manual' AFTER `source_id`,
  ADD COLUMN IF NOT EXISTS `duplicate_hash` VARCHAR(64) DEFAULT NULL AFTER `external_url`,
  ADD COLUMN IF NOT EXISTS `last_scraped_at` DATETIME DEFAULT NULL AFTER `duplicate_hash`;

-- Add indexes on jobs if not exists
CREATE INDEX IF NOT EXISTS `idx_jobs_duplicate_hash` ON `jobs` (`duplicate_hash`);
CREATE INDEX IF NOT EXISTS `idx_jobs_work_mode` ON `jobs` (`work_mode`);
CREATE INDEX IF NOT EXISTS `idx_jobs_is_active` ON `jobs` (`is_active`);

-- 2. Enhance job_sources table
ALTER TABLE `job_sources`
  ADD COLUMN IF NOT EXISTS `source_type` VARCHAR(50) NOT NULL DEFAULT 'api' AFTER `source_name`,
  ADD COLUMN IF NOT EXISTS `base_url` VARCHAR(255) DEFAULT NULL AFTER `source_type`,
  ADD COLUMN IF NOT EXISTS `enabled` TINYINT(1) NOT NULL DEFAULT 1 AFTER `base_url`,
  ADD COLUMN IF NOT EXISTS `scraping_status` VARCHAR(50) NOT NULL DEFAULT 'idle' AFTER `enabled`,
  ADD COLUMN IF NOT EXISTS `error_message` TEXT DEFAULT NULL AFTER `scraping_status`,
  ADD COLUMN IF NOT EXISTS `total_collected` INT NOT NULL DEFAULT 0 AFTER `error_message`,
  ADD COLUMN IF NOT EXISTS `scrape_interval_minutes` INT NOT NULL DEFAULT 360 AFTER `total_collected`;

-- Seed permitted public sources
INSERT INTO `job_sources` (`id`, `source_name`, `source_type`, `base_url`, `api_endpoint`, `enabled`, `scraping_status`, `total_collected`, `scrape_interval_minutes`)
VALUES
  ('src_arbeitnow', 'Arbeitnow Jobs API', 'api', 'https://www.arbeitnow.com', 'https://www.arbeitnow.com/api/job-board-api', 1, 'idle', 0, 180),
  ('src_remoteok', 'RemoteOK Public Feed', 'api', 'https://remoteok.com', 'https://remoteok.com/api', 1, 'idle', 0, 360),
  ('src_jobicy', 'Jobicy Remote API', 'api', 'https://jobicy.com', 'https://jobicy.com/api/v2/remote-jobs', 1, 'idle', 0, 360),
  ('src_greenhouse_automattic', 'Automattic Careers (Greenhouse)', 'scraper', 'https://boards.greenhouse.io', 'https://boards-api.greenhouse.io/v1/boards/automattic/jobs', 1, 'idle', 0, 720),
  ('src_weworkremotely', 'We Work Remotely RSS', 'rss', 'https://weworkremotely.com', 'https://weworkremotely.com/categories/remote-programming-jobs.rss', 1, 'idle', 0, 360)
ON DUPLICATE KEY UPDATE
  `source_name` = VALUES(`source_name`),
  `source_type` = VALUES(`source_type`),
  `base_url` = VALUES(`base_url`),
  `api_endpoint` = VALUES(`api_endpoint`),
  `enabled` = VALUES(`enabled`);

-- 3. Create scraping_logs table
CREATE TABLE IF NOT EXISTS `scraping_logs` (
  `id` VARCHAR(64) NOT NULL,
  `source_id` VARCHAR(64) NOT NULL,
  `started_at` DATETIME NOT NULL,
  `completed_at` DATETIME DEFAULT NULL,
  `collected_count` INT NOT NULL DEFAULT 0,
  `updated_count` INT NOT NULL DEFAULT 0,
  `duplicate_count` INT NOT NULL DEFAULT 0,
  `error_message` TEXT DEFAULT NULL,
  `status` VARCHAR(50) NOT NULL DEFAULT 'success',
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_scraping_logs_source` (`source_id`),
  KEY `idx_scraping_logs_started` (`started_at`),
  KEY `idx_scraping_logs_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Create user_job_matches table for AI personalized match caching
CREATE TABLE IF NOT EXISTS `user_job_matches` (
  `id` VARCHAR(64) NOT NULL,
  `user_id` VARCHAR(64) NOT NULL,
  `job_id` VARCHAR(64) NOT NULL,
  `match_score` INT NOT NULL DEFAULT 0,
  `matching_skills` TEXT DEFAULT NULL,
  `missing_skills` TEXT DEFAULT NULL,
  `compatibility_reasons` TEXT DEFAULT NULL,
  `education_match` TINYINT(1) NOT NULL DEFAULT 1,
  `experience_match` TINYINT(1) NOT NULL DEFAULT 1,
  `calculated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_job_match` (`user_id`, `job_id`),
  KEY `idx_user_matches_user_id` (`user_id`),
  KEY `idx_user_matches_job_id` (`job_id`),
  KEY `idx_user_matches_score` (`match_score`),
  CONSTRAINT `fk_user_job_matches_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_user_job_matches_job` FOREIGN KEY (`job_id`) REFERENCES `jobs` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

