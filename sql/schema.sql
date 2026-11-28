CREATE DATABASE IF NOT EXISTS share_space;
USE share_space;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS reports;
DROP TABLE IF EXISTS transactions;
DROP TABLE IF EXISTS bookings;
DROP TABLE IF EXISTS resources;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;

-- 1. Users Table (Students, Owners, and 1 Admin)
CREATE TABLE users (
    user_id VARCHAR(50) NOT NULL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_encoded VARCHAR(256) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    role ENUM('STUDENT', 'OWNER', 'ADMIN') NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    department VARCHAR(100) DEFAULT NULL,
    roll_number VARCHAR(50) DEFAULT NULL,
    borrow_limit INT DEFAULT 3,
    active_bookings_count INT DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_borrow_limit CHECK (borrow_limit >= 0),
    CONSTRAINT chk_active_bookings CHECK (active_bookings_count >= 0)
);

-- 2. Resources Table (INR pricing, authoritative owner via FK + role trigger)
CREATE TABLE resources (
    resource_id VARCHAR(50) NOT NULL PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    category VARCHAR(50) NOT NULL,
    description TEXT NOT NULL,
    owner_id VARCHAR(50) NOT NULL,
    total_quantity INT NOT NULL,
    available_quantity INT NOT NULL,
    location VARCHAR(150) NOT NULL,
    price_per_day DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (owner_id) REFERENCES users(user_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_total_quantity CHECK (total_quantity >= 0),
    CONSTRAINT chk_available_quantity CHECK (available_quantity >= 0 AND available_quantity <= total_quantity),
    CONSTRAINT chk_price_per_day CHECK (price_per_day >= 0.00)
);

DELIMITER $$
CREATE TRIGGER trg_resources_validate_owner_ins
BEFORE INSERT ON resources
FOR EACH ROW
BEGIN
    DECLARE v_role VARCHAR(20);
    SELECT role INTO v_role FROM users WHERE user_id = NEW.owner_id;
    IF v_role IS NULL OR v_role <> 'OWNER' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Resource owner_id must reference an existing user with role OWNER';
    END IF;
END$$

CREATE TRIGGER trg_resources_validate_owner_upd
BEFORE UPDATE ON resources
FOR EACH ROW
BEGIN
    DECLARE v_role VARCHAR(20);
    SELECT role INTO v_role FROM users WHERE user_id = NEW.owner_id;
    IF v_role IS NULL OR v_role <> 'OWNER' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Resource owner_id must reference an existing user with role OWNER';
    END IF;
END$$
DELIMITER ;

-- 3. Bookings Table (Booking status separated from offline CASH payment_status)
CREATE TABLE bookings (
    booking_id VARCHAR(50) NOT NULL PRIMARY KEY,
    student_id VARCHAR(50) NOT NULL,
    resource_id VARCHAR(50) NOT NULL,
    owner_id VARCHAR(50) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    duration_days INT NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    reserved_quantity INT NOT NULL DEFAULT 0,
    booking_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    purpose TEXT NOT NULL,
    status ENUM('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'RETURNED') NOT NULL DEFAULT 'PENDING',
    payment_status ENUM('UNPAID', 'PAID') NOT NULL DEFAULT 'UNPAID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id) REFERENCES users(user_id) ON UPDATE CASCADE,
    FOREIGN KEY (resource_id) REFERENCES resources(resource_id) ON UPDATE CASCADE,
    FOREIGN KEY (owner_id) REFERENCES users(user_id) ON UPDATE CASCADE,
    CONSTRAINT chk_duration CHECK (duration_days > 0),
    CONSTRAINT chk_booking_quantity CHECK (quantity > 0),
    CONSTRAINT chk_reserved_quantity CHECK (reserved_quantity >= 0 AND reserved_quantity <= quantity),
    CONSTRAINT chk_booking_amount CHECK (booking_amount >= 0.00)
);

-- 4. Cash Payment Transactions Table (1 CASH transaction per paid booking)
CREATE TABLE transactions (
    transaction_id VARCHAR(50) NOT NULL PRIMARY KEY,
    booking_id VARCHAR(50) NOT NULL UNIQUE,
    amount DECIMAL(10, 2) NOT NULL,
    payment_method VARCHAR(20) NOT NULL DEFAULT 'CASH',
    payment_status ENUM('PAID') NOT NULL DEFAULT 'PAID',
    recorded_by VARCHAR(50) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (booking_id) REFERENCES bookings(booking_id) ON UPDATE CASCADE,
    FOREIGN KEY (recorded_by) REFERENCES users(user_id) ON UPDATE CASCADE,
    CONSTRAINT chk_amount CHECK (amount >= 0.00)
);

-- 5. Executive Reports Table
CREATE TABLE reports (
    report_id VARCHAR(50) NOT NULL PRIMARY KEY,
    generated_by VARCHAR(50) NOT NULL,
    generated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total_users INT NOT NULL,
    total_resources INT NOT NULL,
    total_bookings INT NOT NULL,
    summary_content MEDIUMTEXT NOT NULL,
    FOREIGN KEY (generated_by) REFERENCES users(user_id) ON UPDATE CASCADE
);

-- =========================================================================
-- CLEAN EVALUATION DATASET (1 Admin, 2 Owners, 3 Students, 5 Resources)
-- Reversible +5 ASCII shift passwords:
--   Admin@123   -> FirnsE678
--   Owner@123   -> T|sjwE678
--   Student@123 -> XyzijsyE678
-- =========================================================================

INSERT INTO users (
    user_id, name, email, password_encoded, phone, role, status,
    department, roll_number, borrow_limit, active_bookings_count
) VALUES
('ADM-100', 'Dr. Arvind Sharma', 'admin@sharespace.edu', 'FirnsE678', '9876543210', 'ADMIN', 'ACTIVE', 'Administration', NULL, 3, 0),
('OWN-101', 'Prof. Priya Nair', 'priya@college.edu', 'T|sjwE678', '9822334455', 'OWNER', 'ACTIVE', 'Electronics', NULL, 3, 0),
('OWN-102', 'Amit Kumar', 'amit@college.edu', 'T|sjwE678', '9833445566', 'OWNER', 'ACTIVE', 'Computer Center', NULL, 3, 0),
('STU-101', 'Rahul Verma', 'rahul@college.edu', 'XyzijsyE678', '9844556677', 'STUDENT', 'ACTIVE', 'Computer Science', 'CS2023-045', 3, 1),
('STU-102', 'Sneha Patel', 'sneha@college.edu', 'XyzijsyE678', '9855667788', 'STUDENT', 'ACTIVE', 'Mechanical', 'ME2024-012', 3, 0),
('STU-103', 'Aarav Gupta', 'aarav@college.edu', 'XyzijsyE678', '9866778899', 'STUDENT', 'ACTIVE', 'Electronics', 'EC2023-018', 3, 0);

INSERT INTO resources (
    resource_id, name, category, description, owner_id,
    total_quantity, available_quantity, location, price_per_day
) VALUES
('RES-201', 'Laptop', 'LAPTOPS', 'Dell i5 laptop for coding and projects.', 'OWN-101', 3, 2, 'CS Lab 1', 150.00),
('RES-202', 'DSLR Camera', 'CAMERAS', 'Canon DSLR camera with lens for campus events.', 'OWN-101', 2, 2, 'Media Room', 250.00),
('RES-203', 'Projector', 'PROJECTORS', 'Full HD projector with HDMI cable.', 'OWN-102', 2, 1, 'AV Room', 200.00),
('RES-204', 'Scientific Calculator', 'OTHER', 'Casio scientific calculator for exams and labs.', 'OWN-102', 5, 5, 'Library Desk', 20.00),
('RES-205', 'Badminton Kit', 'SPORTS', 'Two badminton rackets and shuttlecocks.', 'OWN-102', 4, 4, 'Sports Room', 50.00);

-- Sample demo bookings & demo CASH transaction
INSERT INTO bookings (
    booking_id, student_id, resource_id, owner_id,
    start_date, end_date, duration_days, quantity, reserved_quantity, booking_amount, purpose, status, payment_status
) VALUES
('BKG-1001', 'STU-101', 'RES-201', 'OWN-101', '2026-11-27', '2026-11-29', 2, 1, 1, 300.00, 'Sample demo: Final year project coding', 'APPROVED', 'PAID'),
('BKG-1002', 'STU-102', 'RES-203', 'OWN-102', '2026-11-28', '2026-11-29', 1, 1, 1, 200.00, 'Sample demo: Seminar presentation', 'PENDING', 'UNPAID');

INSERT INTO transactions (
    transaction_id, booking_id, amount, payment_method, payment_status, recorded_by
) VALUES
('TXN-5001', 'BKG-1001', 300.00, 'CASH', 'PAID', 'OWN-101');
