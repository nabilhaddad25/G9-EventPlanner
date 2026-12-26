-- TEMPORARY, only until the real events table exists (PB-07). Delete this file then.
-- It gives the guest page one event to show. It does nothing if the events table already exists.
USE eventplanner;

CREATE TABLE IF NOT EXISTS events (
    id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    title VARCHAR(100) NOT NULL,
    event_type VARCHAR(50),
    from_date DATE,
    to_date DATE,
    start_time TIME,
    location VARCHAR(100),
    guest_count INT,
    budget DECIMAL(10,2),
    status ENUM('PLANNING', 'CLOSED') NOT NULL DEFAULT 'PLANNING'
);

INSERT IGNORE INTO events (id, customer_id, title, event_type, from_date, to_date, start_time, location, guest_count, budget)
VALUES (5, 3, 'החתונה של דנה ואמיר', 'חתונה', '2027-06-10', '2027-06-10', '19:30:00', 'אולמי הכרמל, דרך הים 8, חיפה', 250, 80000);
