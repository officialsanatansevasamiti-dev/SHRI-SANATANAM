-- Sanatanam Granthalay - Personalized Isht Devta Logo Database Schema
-- Run this SQL script on shrisanatanam.com MySQL database

CREATE TABLE IF NOT EXISTS `user_isht_logos` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `identity` VARCHAR(191) NOT NULL UNIQUE,
  `selected_deity` VARCHAR(50) NOT NULL DEFAULT 'default',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX `idx_identity` (`identity`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Ensure table for memberships exists or hooks into existing schema
CREATE TABLE IF NOT EXISTS `user_memberships` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `identity` VARCHAR(191) NOT NULL,
  `plan_code` VARCHAR(100) NOT NULL,
  `status` VARCHAR(50) NOT NULL DEFAULT 'active',
  `expires_at` DATETIME NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX `idx_identity_status` (`identity`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
