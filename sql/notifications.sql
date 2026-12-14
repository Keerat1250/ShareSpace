-- Adds the two notification tables to an existing ShareSpace database.
-- It only creates new tables: no existing table or record is changed.
-- Run it once. Do not run schema.sql, which drops all your data.

USE share_space;

-- Notification history. One user hears about one event of a booking only once.
CREATE TABLE IF NOT EXISTS notifications (
    notification_id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id VARCHAR(50) NOT NULL,
    booking_id VARCHAR(50) NOT NULL,
    type ENUM('REQUESTED', 'APPROVED', 'REJECTED', 'DUE_SOON', 'OVERDUE', 'RETURNED') NOT NULL,
    message VARCHAR(500) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_notification_event UNIQUE (user_id, booking_id, type),
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON UPDATE CASCADE,
    FOREIGN KEY (booking_id) REFERENCES bookings(booking_id) ON UPDATE CASCADE
);

-- Browsers that receive Web Push. The endpoint is the primary key, so a browser
-- belongs to one account at a time: when someone else enables notifications
-- there, the row is moved to them. Endpoints are case-sensitive, hence ascii_bin.
CREATE TABLE IF NOT EXISTS push_subscriptions (
    endpoint VARCHAR(700) CHARACTER SET ascii COLLATE ascii_bin NOT NULL PRIMARY KEY,
    user_id VARCHAR(50) NOT NULL,
    p256dh VARCHAR(100) NOT NULL,
    auth VARCHAR(50) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON UPDATE CASCADE
);
