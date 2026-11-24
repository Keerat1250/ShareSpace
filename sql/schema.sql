-- ====================================================================
-- SHARESPACE: COLLEGE RESOURCE SHARING PLATFORM
-- Relational Database Schema (MySQL 8.0+)
-- Database: sharespace
-- ====================================================================

CREATE DATABASE IF NOT EXISTS `sharespace`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `sharespace`;

-- Disable foreign key checks for clean re-creation
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS `reports`;
DROP TABLE IF EXISTS `transactions`;
DROP TABLE IF EXISTS `bookings`;
DROP TABLE IF EXISTS `resources`;
DROP TABLE IF EXISTS `users`;
SET FOREIGN_KEY_CHECKS = 1;

-- --------------------------------------------------------------------
-- 1. Table: users
-- Models Students, Resource Owners, and System Administrators
-- --------------------------------------------------------------------
CREATE TABLE `users` (
    `user_id` VARCHAR(50) NOT NULL,
    `name` VARCHAR(100) NOT NULL,
    `email` VARCHAR(100) NOT NULL,
    `password_hash` VARCHAR(256) NOT NULL,
    `phone` VARCHAR(20) NOT NULL,
    `role` ENUM('STUDENT', 'OWNER', 'ADMIN') NOT NULL,
    `status` VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    
    -- Student specific fields
    `roll_number` VARCHAR(50) DEFAULT NULL,
    `department` VARCHAR(100) DEFAULT NULL,
    `academic_year` VARCHAR(50) DEFAULT NULL,
    `borrow_limit` INT DEFAULT 3,
    `active_bookings_count` INT DEFAULT 0,
    `reputation_score` DECIMAL(3, 2) DEFAULT 5.00,
    
    -- Owner specific fields
    `staff_id` VARCHAR(50) DEFAULT NULL,
    `contact_preference` VARCHAR(20) DEFAULT 'EMAIL',
    `total_resources_listed` INT DEFAULT 0,
    
    -- Admin specific fields
    `admin_code` VARCHAR(50) DEFAULT NULL,
    `privilege_level` VARCHAR(50) DEFAULT 'SUPER_ADMIN',
    
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    PRIMARY KEY (`user_id`),
    UNIQUE KEY `uq_users_email` (`email`),
    CONSTRAINT `chk_borrow_limit` CHECK (`borrow_limit` >= 0),
    CONSTRAINT `chk_active_bookings` CHECK (`active_bookings_count` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------------------
-- 2. Table: resources
-- Physical assets, laboratory tools, audiovisual gear and campus spaces
-- --------------------------------------------------------------------
CREATE TABLE `resources` (
    `resource_id` VARCHAR(50) NOT NULL,
    `name` VARCHAR(150) NOT NULL,
    `category` VARCHAR(50) NOT NULL,
    `description` TEXT NOT NULL,
    `owner_id` VARCHAR(50) NOT NULL,
    `owner_name` VARCHAR(100) NOT NULL,
    `total_quantity` INT NOT NULL,
    `available_quantity` INT NOT NULL,
    `location` VARCHAR(150) NOT NULL,
    `item_condition` VARCHAR(50) NOT NULL DEFAULT 'GOOD',
    `requires_approval` BOOLEAN NOT NULL DEFAULT TRUE,
    `price_per_day` DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    PRIMARY KEY (`resource_id`),
    KEY `idx_resources_owner` (`owner_id`),
    KEY `idx_resources_category` (`category`),
    CONSTRAINT `fk_resources_owner` FOREIGN KEY (`owner_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `chk_total_quantity` CHECK (`total_quantity` >= 0),
    CONSTRAINT `chk_available_quantity` CHECK (`available_quantity` >= 0 AND `available_quantity` <= `total_quantity`),
    CONSTRAINT `chk_price_per_day` CHECK (`price_per_day` >= 0.00)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------------------
-- 3. Table: bookings
-- Resource reservation requests with rigorous lifecycle status tracking
-- --------------------------------------------------------------------
CREATE TABLE `bookings` (
    `booking_id` VARCHAR(50) NOT NULL,
    `student_id` VARCHAR(50) NOT NULL,
    `student_name` VARCHAR(100) NOT NULL,
    `resource_id` VARCHAR(50) NOT NULL,
    `resource_name` VARCHAR(150) NOT NULL,
    `owner_id` VARCHAR(50) NOT NULL,
    `owner_name` VARCHAR(100) NOT NULL,
    `request_date` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `start_date` DATE NOT NULL,
    `end_date` DATE NOT NULL,
    `duration_days` INT NOT NULL,
    `purpose` TEXT NOT NULL,
    `status` VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    `remarks` TEXT DEFAULT NULL,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    PRIMARY KEY (`booking_id`),
    KEY `idx_bookings_student` (`student_id`),
    KEY `idx_bookings_owner` (`owner_id`),
    KEY `idx_bookings_resource` (`resource_id`),
    KEY `idx_bookings_status` (`status`),
    CONSTRAINT `fk_bookings_student` FOREIGN KEY (`student_id`) REFERENCES `users` (`user_id`) ON UPDATE CASCADE,
    CONSTRAINT `fk_bookings_resource` FOREIGN KEY (`resource_id`) REFERENCES `resources` (`resource_id`) ON UPDATE CASCADE,
    CONSTRAINT `fk_bookings_owner` FOREIGN KEY (`owner_id`) REFERENCES `users` (`user_id`) ON UPDATE CASCADE,
    CONSTRAINT `chk_duration` CHECK (`duration_days` > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------------------
-- 4. Table: transactions
-- Monetary and collateral deposit ledger records
-- --------------------------------------------------------------------
CREATE TABLE `transactions` (
    `transaction_id` VARCHAR(50) NOT NULL,
    `booking_id` VARCHAR(50) NOT NULL,
    `user_id` VARCHAR(50) NOT NULL,
    `transaction_type` VARCHAR(50) NOT NULL,
    `amount` DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    `status` VARCHAR(30) NOT NULL DEFAULT 'SUCCESS',
    `payment_method` VARCHAR(50) NOT NULL DEFAULT 'COLLEGE_ID',
    `timestamp` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `reference_code` VARCHAR(100) NOT NULL,
    
    PRIMARY KEY (`transaction_id`),
    UNIQUE KEY `uq_transactions_ref` (`reference_code`),
    KEY `idx_transactions_booking` (`booking_id`),
    KEY `idx_transactions_user` (`user_id`),
    CONSTRAINT `fk_transactions_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON UPDATE CASCADE,
    CONSTRAINT `fk_transactions_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON UPDATE CASCADE,
    CONSTRAINT `chk_amount` CHECK (`amount` >= 0.00)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------------------
-- 5. Table: reports
-- Audit records of platform utilization and executive summaries
-- --------------------------------------------------------------------
CREATE TABLE `reports` (
    `report_id` VARCHAR(50) NOT NULL,
    `report_type` VARCHAR(100) NOT NULL,
    `generated_by` VARCHAR(50) NOT NULL,
    `generated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `total_users` INT NOT NULL,
    `total_resources` INT NOT NULL,
    `total_bookings` INT NOT NULL,
    `utilization_rate` DECIMAL(5, 2) NOT NULL,
    `summary_content` MEDIUMTEXT NOT NULL,
    
    PRIMARY KEY (`report_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------------------
-- Initial Seed Data: Users
-- --------------------------------------------------------------------
-- Password for all seed users is [Name]@123 or Admin@123 hashed via SHA-256 + salt
-- Salt: ShareSpace@2026_UnivSalt#
INSERT INTO `users` (`user_id`, `name`, `email`, `password_hash`, `phone`, `role`, `status`, `admin_code`, `privilege_level`)
VALUES ('ADM-100', 'Dr. Arvind Sharma', 'admin@sharespace.edu', '8ac8cebb95d5c965f9534b656bca14f0d44a929c1f7d0123f6529f492a071493', '9876543210', 'ADMIN', 'ACTIVE', 'ADM-SUPER-01', 'SUPER_ADMIN')
ON DUPLICATE KEY UPDATE `name`=`name`, `password_hash`='8ac8cebb95d5c965f9534b656bca14f0d44a929c1f7d0123f6529f492a071493';

INSERT INTO `users` (`user_id`, `name`, `email`, `password_hash`, `phone`, `role`, `status`, `staff_id`, `department`, `contact_preference`, `total_resources_listed`)
VALUES ('OWN-101', 'Prof. Priya Nair', 'priya@college.edu', 'be455d4c9763095b763ef6721e2aad1b879b0e09c6681ae8872bc01bbf49b386', '9822334455', 'OWNER', 'ACTIVE', 'FAC-ECE-402', 'Electronics & Communication Engineering', 'EMAIL', 3),
       ('OWN-102', 'Amit Kumar', 'amit@college.edu', '709af4d524ac0013ca9fbf3851006d9154cee1806e84acb9655d39a775d5841b', '9833445566', 'OWNER', 'ACTIVE', 'STAFF-MED-12', 'Central Media & Innovation Lab', 'PHONE', 3)
ON DUPLICATE KEY UPDATE `name`=`name`, `password_hash`=VALUES(`password_hash`);

INSERT INTO `users` (`user_id`, `name`, `email`, `password_hash`, `phone`, `role`, `status`, `roll_number`, `department`, `academic_year`, `borrow_limit`, `active_bookings_count`, `reputation_score`)
VALUES ('STU-103', 'Rahul Verma', 'rahul@college.edu', '70c380bc4cef1f88dbd82ae206deadab3f4b621459e73f8329272e30750ad15c', '9844556677', 'STUDENT', 'ACTIVE', 'CS2023-045', 'Computer Science & Engineering', '3rd Year', 3, 0, 4.90),
       ('STU-104', 'Sneha Patel', 'sneha@college.edu', 'cca46f84324ffded1762379ef510bc22b8ecf17a7443d2953c86749414a527d0', '9855667788', 'STUDENT', 'ACTIVE', 'ME2024-012', 'Mechanical Engineering', '2nd Year', 3, 0, 4.70)
ON DUPLICATE KEY UPDATE `name`=`name`, `password_hash`=VALUES(`password_hash`);

-- --------------------------------------------------------------------
-- Initial Seed Data: Resources
-- --------------------------------------------------------------------
INSERT INTO `resources` (`resource_id`, `name`, `category`, `description`, `owner_id`, `owner_name`, `total_quantity`, `available_quantity`, `location`, `item_condition`, `requires_approval`, `price_per_day`)
VALUES
('RES-201', 'Dell XPS 15 High-Performance Laptop', 'LAPTOPS', 'Intel i9, 32GB RAM, RTX 4070. Ideal for ML/AI and rendering projects.', 'OWN-101', 'Prof. Priya Nair', 2, 2, 'ECE Lab Block B - Room 204', 'EXCELLENT', TRUE, 15.00),
('RES-202', 'Sony Alpha A7 IV 4K Mirrorless Camera Kit', 'CAMERAS', 'Full frame 33MP camera with 24-70mm f/2.8 GM lens, tripod & 128GB card.', 'OWN-101', 'Prof. Priya Nair', 1, 1, 'ECE Media Cabinet #3', 'NEW', TRUE, 25.00),
('RES-203', 'Epson EB-2250U 5000 Lumens Full HD Projector', 'PROJECTORS', 'Ultra-bright wireless projector with HDMI & VGA cables for symposiums.', 'OWN-102', 'Amit Kumar', 3, 3, 'Central Media Lab Desk', 'GOOD', TRUE, 10.00),
('RES-204', 'Rigol DS1054Z 50MHz 4-Channel Digital Oscilloscope', 'LAB_EQUIPMENT', 'Essential for VLSI, signal processing, and embedded systems hardware debugging.', 'OWN-101', 'Prof. Priya Nair', 2, 2, 'Analog Electronics Lab Shelf A', 'GOOD', TRUE, 0.00),
('RES-205', 'Introduction to Algorithms (CLRS 4th Edition)', 'BOOKS', 'Hardcover copy of MIT Press algorithms reference text.', 'OWN-102', 'Amit Kumar', 4, 4, 'Departmental Reading Library', 'EXCELLENT', FALSE, 0.00),
('RES-206', 'Robotics Innovation Workstation (Bench #4)', 'STUDY_SPACES', 'Dedicated ESD safe bench with soldering station and dual monitors.', 'OWN-102', 'Amit Kumar', 1, 1, 'Campus Innovation Hub - 1st Floor', 'GOOD', TRUE, 5.00)
ON DUPLICATE KEY UPDATE `name`=`name`;
