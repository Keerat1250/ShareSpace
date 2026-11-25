Create database IF NOT EXISTS Share_Space;
Use Share_Space;
CREATE TABLE IF NOT EXISTS users (
    user_id VARCHAR(50) NOT NULL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(256) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    role ENUM('STUDENT', 'OWNER', 'ADMIN') NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    roll_number VARCHAR(50) DEFAULT NULL,
    department VARCHAR(100) DEFAULT NULL,
    academic_year VARCHAR(50) DEFAULT NULL,
    borrow_limit INT DEFAULT 3,
    active_bookings_count INT DEFAULT 0,
    reputation_score DECIMAL(3, 2) DEFAULT 5.00,
    staff_id VARCHAR(50) DEFAULT NULL,
    contact_preference VARCHAR(20) DEFAULT 'EMAIL',
    total_resources_listed INT DEFAULT 0,
    admin_code VARCHAR(50) DEFAULT NULL,
    privilege_level VARCHAR(50) DEFAULT 'SUPER_ADMIN',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_borrow_limit CHECK (borrow_limit >= 0),
    CONSTRAINT chk_active_bookings CHECK (active_bookings_count >= 0)
);

CREATE TABLE IF NOT EXISTS resources (
    resource_id VARCHAR(50) NOT NULL PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    category VARCHAR(50) NOT NULL,
    description TEXT NOT NULL,
    owner_id VARCHAR(50) NOT NULL,
    owner_name VARCHAR(100) NOT NULL,
    total_quantity INT NOT NULL,
    available_quantity INT NOT NULL,
    location VARCHAR(150) NOT NULL,
    item_condition VARCHAR(50) NOT NULL DEFAULT 'GOOD',
    requires_approval BOOLEAN NOT NULL DEFAULT TRUE,
    price_per_day DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (owner_id) REFERENCES users(user_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_total_quantity CHECK (total_quantity >= 0),
    CONSTRAINT chk_available_quantity CHECK (available_quantity >= 0 AND available_quantity <= total_quantity),
    CONSTRAINT chk_price_per_day CHECK (price_per_day >= 0.00)
);

CREATE TABLE IF NOT EXISTS bookings (
    booking_id VARCHAR(50) NOT NULL PRIMARY KEY,
    student_id VARCHAR(50) NOT NULL,
    student_name VARCHAR(100) NOT NULL,
    resource_id VARCHAR(50) NOT NULL,
    resource_name VARCHAR(150) NOT NULL,
    owner_id VARCHAR(50) NOT NULL,
    owner_name VARCHAR(100) NOT NULL,
    request_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    duration_days INT NOT NULL,
    purpose TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    remarks TEXT DEFAULT NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id) REFERENCES users(user_id) ON UPDATE CASCADE,
    FOREIGN KEY (resource_id) REFERENCES resources(resource_id) ON UPDATE CASCADE,
    FOREIGN KEY (owner_id) REFERENCES users(user_id) ON UPDATE CASCADE,
    CONSTRAINT chk_duration CHECK (duration_days > 0)
);
CREATE TABLE IF NOT EXISTS transactions (
    transaction_id VARCHAR(50) NOT NULL PRIMARY KEY,
    booking_id VARCHAR(50) NOT NULL,
    user_id VARCHAR(50) NOT NULL,
    transaction_type VARCHAR(50) NOT NULL,
    amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    status VARCHAR(30) NOT NULL DEFAULT 'SUCCESS',
    payment_method VARCHAR(50) NOT NULL DEFAULT 'COLLEGE_ID',
    timestamp DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reference_code VARCHAR(100) NOT NULL UNIQUE,
    FOREIGN KEY (booking_id) REFERENCES bookings(booking_id) ON UPDATE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON UPDATE CASCADE,
    CONSTRAINT chk_amount CHECK (amount >= 0.00)
);
CREATE TABLE IF NOT EXISTS reports (
    report_id VARCHAR(50) NOT NULL PRIMARY KEY,
    report_type VARCHAR(100) NOT NULL,
    generated_by VARCHAR(50) NOT NULL,
    generated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total_users INT NOT NULL,
    total_resources INT NOT NULL,
    total_bookings INT NOT NULL,
    utilization_rate DECIMAL(5, 2) NOT NULL,
    summary_content MEDIUMTEXT NOT NULL
);

INSERT IGNORE INTO users (
    user_id, name, email, password_hash, phone, role, status,
    roll_number, department, academic_year, borrow_limit, active_bookings_count, reputation_score,
    staff_id, contact_preference, total_resources_listed, admin_code, privilege_level
) VALUES
('ADM-100', 'Dr. Arvind Sharma', 'admin@sharespace.edu', '8ac8cebb95d5c965f9534b656bca14f0d44a929c1f7d0123f6529f492a071493', '9876543210', 'ADMIN', 'ACTIVE', NULL, 'Central Administration', NULL, 3, 0, 5.00, NULL, 'EMAIL', 0, 'ADM-SUPER-01', 'SUPER_ADMIN'),
('OWN-101', 'Prof. Priya Nair', 'priya@college.edu', '2f1f7c99675d61022f481e2b3e3203a5bbb10f2510d4bc783886df69a53d1d4e', '9822334455', 'OWNER', 'ACTIVE', NULL, 'Electronics & Communication Engineering', NULL, 3, 0, 4.90, 'FAC-ECE-402', 'EMAIL', 3, NULL, NULL),
('OWN-102', 'Amit Kumar', 'amit@college.edu', '2f1f7c99675d61022f481e2b3e3203a5bbb10f2510d4bc783886df69a53d1d4e', '9833445566', 'OWNER', 'ACTIVE', NULL, 'Central Media & Innovation Lab', NULL, 3, 0, 4.80, 'STAFF-MED-12', 'PHONE', 3, NULL, NULL),
('OWN-103', 'Dr. Meera Iyer', 'meera@college.edu', '2f1f7c99675d61022f481e2b3e3203a5bbb10f2510d4bc783886df69a53d1d4e', '9811223344', 'OWNER', 'ACTIVE', NULL, 'Embedded Systems Lab', NULL, 3, 0, 4.95, 'FAC-EMB-208', 'EMAIL', 2, NULL, NULL),
('OWN-104', 'Prof. Vikram Rao', 'vikram@college.edu', '2f1f7c99675d61022f481e2b3e3203a5bbb10f2510d4bc783886df69a53d1d4e', '9899887766', 'OWNER', 'ACTIVE', NULL, 'Physical Education & Mathematics', NULL, 3, 0, 4.75, 'FAC-GEN-115', 'EMAIL', 2, NULL, NULL),
('STU-105', 'Rahul Verma', 'rahul@college.edu', '455068d7ee5c8fa276b4eb376d13ad097342fce933e2baaf56c780a7d078deb7', '9844556677', 'STUDENT', 'ACTIVE', 'CS2023-045', 'Computer Science & Engineering', '3rd Year', 3, 1, 4.90, NULL, 'EMAIL', 0, NULL, NULL),
('STU-106', 'Sneha Patel', 'sneha@college.edu', '455068d7ee5c8fa276b4eb376d13ad097342fce933e2baaf56c780a7d078deb7', '9855667788', 'STUDENT', 'ACTIVE', 'ME2024-012', 'Mechanical Engineering', '2nd Year', 3, 1, 4.70, NULL, 'EMAIL', 0, NULL, NULL),
('STU-107', 'Aarav Gupta', 'aarav@college.edu', '455068d7ee5c8fa276b4eb376d13ad097342fce933e2baaf56c780a7d078deb7', '9866778899', 'STUDENT', 'ACTIVE', 'EC2023-018', 'Electronics & Communication Engineering', '3rd Year', 3, 0, 4.60, NULL, 'EMAIL', 0, NULL, NULL),
('STU-108', 'Kavya Nair', 'kavya@college.edu', '455068d7ee5c8fa276b4eb376d13ad097342fce933e2baaf56c780a7d078deb7', '9877889900', 'STUDENT', 'ACTIVE', 'BT2024-031', 'Biotechnology', '2nd Year', 3, 0, 4.85, NULL, 'EMAIL', 0, NULL, NULL),
('STU-109', 'Rohan Sharma', 'rohan@college.edu', '455068d7ee5c8fa276b4eb376d13ad097342fce933e2baaf56c780a7d078deb7', '9888990011', 'STUDENT', 'ACTIVE', 'CE2022-009', 'Civil Engineering', '4th Year', 3, 0, 4.50, NULL, 'EMAIL', 0, NULL, NULL);

INSERT IGNORE INTO resources (
    resource_id, name, category, description, owner_id, owner_name,
    total_quantity, available_quantity, location, item_condition, requires_approval, price_per_day
) VALUES
('RES-201', 'Dell XPS 15 High-Performance Laptop', 'LAPTOPS', 'Intel i9, 32GB RAM, RTX 4070 for ML and rendering projects.', 'OWN-101', 'Prof. Priya Nair', 3, 2, 'ECE Lab Block B - Room 204', 'EXCELLENT', TRUE, 15.00),
('RES-202', 'Sony Alpha A7 IV 4K Camera Kit', 'CAMERAS', '33MP full-frame camera with 24-70mm lens and tripod.', 'OWN-101', 'Prof. Priya Nair', 2, 1, 'ECE Media Cabinet #3', 'NEW', TRUE, 25.00),
('RES-203', 'Epson EB-2250U Full HD Projector', 'PROJECTORS', '5000 lumens wireless projector with HDMI and VGA cables.', 'OWN-102', 'Amit Kumar', 3, 3, 'Central Media Lab Desk', 'GOOD', TRUE, 10.00),
('RES-204', 'Rigol DS1054Z Digital Oscilloscope', 'LAB_EQUIPMENT', '50MHz 4-channel oscilloscope for hardware debugging.', 'OWN-101', 'Prof. Priya Nair', 2, 2, 'Analog Electronics Lab Shelf A', 'GOOD', TRUE, 0.00),
('RES-205', 'Introduction to Algorithms (CLRS 4th Ed)', 'BOOKS', 'Hardcover MIT Press reference textbook for algorithms.', 'OWN-102', 'Amit Kumar', 5, 5, 'Departmental Reading Library', 'EXCELLENT', FALSE, 0.00),
('RES-206', 'Robotics Innovation Bench #4', 'STUDY_SPACES', 'ESD-safe workstation with soldering station and dual monitors.', 'OWN-102', 'Amit Kumar', 1, 1, 'Campus Innovation Hub - 1st Floor', 'GOOD', TRUE, 5.00),
('RES-207', 'Arduino Mega 2560 Starter Kit', 'LAB_EQUIPMENT', 'Microcontroller board with sensors, jumper wires, and breadboard.', 'OWN-103', 'Dr. Meera Iyer', 4, 4, 'Embedded Systems Lab Rack 2', 'NEW', TRUE, 3.00),
('RES-208', 'DJI Ronin-SC Gimbal Stabilizer', 'CAMERAS', '3-axis handheld gimbal stabilizer for campus video production.', 'OWN-103', 'Dr. Meera Iyer', 2, 2, 'Embedded Media Locker B', 'EXCELLENT', TRUE, 12.00),
('RES-209', 'Yonex Badminton Tournament Kit', 'SPORTS', 'Two carbon rackets, shuttlecocks, and portable court net.', 'OWN-104', 'Prof. Vikram Rao', 6, 6, 'Sports Complex Equipment Room', 'GOOD', FALSE, 2.00),
('RES-210', 'TI-84 Plus CE Graphing Calculator', 'OTHER', 'Color graphing calculator for calculus and statistics exams.', 'OWN-104', 'Prof. Vikram Rao', 4, 4, 'Academic Support Counter 1', 'FAIR', FALSE, 1.50);

INSERT IGNORE INTO bookings (
    booking_id, student_id, student_name, resource_id, resource_name,
    owner_id, owner_name, request_date, start_date, end_date, duration_days, purpose, status, remarks
) VALUES
('BKG-1001', 'STU-105', 'Rahul Verma', 'RES-201', 'Dell XPS 15 High-Performance Laptop', 'OWN-101', 'Prof. Priya Nair', '2026-11-24 09:30:00', '2026-11-24', '2026-11-27', 3, 'Deep learning vision model training', 'APPROVED', 'Approved for lab project use'),
('BKG-1002', 'STU-106', 'Sneha Patel', 'RES-202', 'Sony Alpha A7 IV 4K Camera Kit', 'OWN-101', 'Prof. Priya Nair', '2026-11-24 11:00:00', '2026-11-24', '2026-11-26', 2, 'Mechanical department symposium coverage', 'APPROVED', 'Collect from ECE Media Cabinet #3'),
('BKG-1003', 'STU-107', 'Aarav Gupta', 'RES-203', 'Epson EB-2250U Full HD Projector', 'OWN-102', 'Amit Kumar', '2026-11-10 10:00:00', '2026-11-10', '2026-11-12', 2, 'Robotics club seminar presentation', 'RETURNED', 'Returned and verified'),
('BKG-1004', 'STU-108', 'Kavya Nair', 'RES-204', 'Rigol DS1054Z Digital Oscilloscope', 'OWN-101', 'Prof. Priya Nair', '2026-11-12 14:15:00', '2026-11-12', '2026-11-15', 3, 'Biosensor signal waveform analysis', 'RETURNED', 'Returned and verified'),
('BKG-1005', 'STU-109', 'Rohan Sharma', 'RES-205', 'Introduction to Algorithms (CLRS 4th Ed)', 'OWN-102', 'Amit Kumar', '2026-11-14 09:00:00', '2026-11-14', '2026-11-19', 5, 'Graph algorithms exam preparation', 'RETURNED', 'Returned and verified'),
('BKG-1006', 'STU-105', 'Rahul Verma', 'RES-207', 'Arduino Mega 2560 Starter Kit', 'OWN-103', 'Dr. Meera Iyer', '2026-11-16 15:20:00', '2026-11-16', '2026-11-18', 2, 'IoT sensor gateway prototype', 'RETURNED', 'Returned and verified'),
('BKG-1007', 'STU-106', 'Sneha Patel', 'RES-208', 'DJI Ronin-SC Gimbal Stabilizer', 'OWN-103', 'Dr. Meera Iyer', '2026-11-25 08:45:00', '2026-11-25', '2026-11-27', 2, 'Campus tech fest promo video', 'PENDING', 'Awaiting owner review'),
('BKG-1008', 'STU-107', 'Aarav Gupta', 'RES-209', 'Yonex Badminton Tournament Kit', 'OWN-104', 'Prof. Vikram Rao', '2026-11-25 10:10:00', '2026-11-25', '2026-11-28', 3, 'Inter-department sports practice', 'PENDING', 'Awaiting owner review'),
('BKG-1009', 'STU-108', 'Kavya Nair', 'RES-206', 'Robotics Innovation Bench #4', 'OWN-102', 'Amit Kumar', '2026-11-20 13:00:00', '2026-11-20', '2026-11-21', 1, 'PCB soldering session', 'REJECTED', 'Bench reserved for maintenance'),
('BKG-1010', 'STU-109', 'Rohan Sharma', 'RES-210', 'TI-84 Plus CE Graphing Calculator', 'OWN-104', 'Prof. Vikram Rao', '2026-11-22 16:00:00', '2026-11-22', '2026-11-24', 2, 'Numerical methods practice', 'CANCELLED', 'Cancelled by student');

INSERT IGNORE INTO transactions (
    transaction_id, booking_id, user_id, transaction_type, amount,
    status, payment_method, timestamp, reference_code
) VALUES
('TXN-5001', 'BKG-1001', 'STU-105', 'BOOKING_FEE', 45.00, 'SUCCESS', 'COLLEGE_ID', '2026-11-24 09:45:00', 'REF-APP-BKG-1001'),
('TXN-5002', 'BKG-1002', 'STU-106', 'BOOKING_FEE', 50.00, 'SUCCESS', 'COLLEGE_ID', '2026-11-24 11:15:00', 'REF-APP-BKG-1002'),
('TXN-5003', 'BKG-1003', 'STU-107', 'BOOKING_FEE', 20.00, 'SUCCESS', 'COLLEGE_ID', '2026-11-10 10:15:00', 'REF-APP-BKG-1003'),
('TXN-5004', 'BKG-1003', 'STU-107', 'RETURN_VERIFICATION', 0.00, 'SUCCESS', 'COLLEGE_ID', '2026-11-12 17:00:00', 'REF-RET-BKG-1003'),
('TXN-5005', 'BKG-1004', 'STU-108', 'WAIVED', 0.00, 'SUCCESS', 'COLLEGE_ID', '2026-11-12 14:30:00', 'REF-APP-BKG-1004'),
('TXN-5006', 'BKG-1004', 'STU-108', 'RETURN_VERIFICATION', 0.00, 'SUCCESS', 'COLLEGE_ID', '2026-11-15 16:30:00', 'REF-RET-BKG-1004'),
('TXN-5007', 'BKG-1005', 'STU-109', 'WAIVED', 0.00, 'SUCCESS', 'COLLEGE_ID', '2026-11-14 09:15:00', 'REF-APP-BKG-1005'),
('TXN-5008', 'BKG-1005', 'STU-109', 'RETURN_VERIFICATION', 0.00, 'SUCCESS', 'COLLEGE_ID', '2026-11-19 15:45:00', 'REF-RET-BKG-1005'),
('TXN-5009', 'BKG-1006', 'STU-105', 'BOOKING_FEE', 6.00, 'SUCCESS', 'COLLEGE_ID', '2026-11-16 15:30:00', 'REF-APP-BKG-1006'),
('TXN-5010', 'BKG-1006', 'STU-105', 'RETURN_VERIFICATION', 0.00, 'SUCCESS', 'COLLEGE_ID', '2026-11-18 18:00:00', 'REF-RET-BKG-1006');

INSERT IGNORE INTO reports (
    report_id, report_type, generated_by, generated_at,
    total_users, total_resources, total_bookings, utilization_rate, summary_content
) VALUES
('RPT-9001', 'EXECUTIVE_SUMMARY', 'ADM-100', '2026-11-15 10:00:00', 10, 10, 4, 3.13, 'Mid-November utilization snapshot: 1 unit checked out across 32 total units.'),
('RPT-9002', 'EXECUTIVE_SUMMARY', 'ADM-100', '2026-11-16 10:00:00', 10, 10, 5, 3.13, 'Lab equipment demand increased for embedded systems coursework.'),
('RPT-9003', 'EXECUTIVE_SUMMARY', 'ADM-100', '2026-11-17 10:00:00', 10, 10, 6, 6.25, 'Two active reservations across laptops and Arduino kits.'),
('RPT-9004', 'EXECUTIVE_SUMMARY', 'ADM-100', '2026-11-18 10:00:00', 10, 10, 6, 3.13, 'Arduino Mega kit returned cleanly; no overdue items.'),
('RPT-9005', 'EXECUTIVE_SUMMARY', 'ADM-100', '2026-11-19 10:00:00', 10, 10, 6, 0.00, 'All mid-month borrowings returned and verified.'),
('RPT-9006', 'EXECUTIVE_SUMMARY', 'ADM-100', '2026-11-20 10:00:00', 10, 10, 7, 0.00, 'Study space booking rejected during scheduled bench maintenance.'),
('RPT-9007', 'EXECUTIVE_SUMMARY', 'ADM-100', '2026-11-21 10:00:00', 10, 10, 7, 0.00, 'Weekly inventory audit completed with 100% stock reconciliation.'),
('RPT-9008', 'EXECUTIVE_SUMMARY', 'ADM-100', '2026-11-22 10:00:00', 10, 10, 8, 0.00, 'Calculator booking cancelled prior to pickup.'),
('RPT-9009', 'EXECUTIVE_SUMMARY', 'ADM-100', '2026-11-24 18:00:00', 10, 10, 9, 6.25, 'Dell XPS 15 and Sony A7 IV approved and checked out.'),
('RPT-9010', 'EXECUTIVE_SUMMARY', 'ADM-100', '2026-11-25 12:00:00', 10, 10, 10, 6.25, 'Current status: 10 users, 10 resources (30/32 available), 10 bookings.');

Select * from users;

