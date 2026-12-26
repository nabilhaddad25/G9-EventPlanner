-- PB-22 + PB-23: guest page, guests and seating.
-- Run in MySQL Workbench after docs/vendors.sql. Running it again resets the guests.
USE eventplanner;

DROP TABLE IF EXISTS seat_assignments, seating_tables, seating_plans, guests, guest_pages;

-- event_id points to events(id). The foreign key is added when the events table is final (PB-07).
CREATE TABLE guest_pages (
    event_id INT PRIMARY KEY,
    link_token VARCHAR(20) NOT NULL UNIQUE,
    welcome_text VARCHAR(300) NOT NULL DEFAULT '',
    show_location BOOLEAN NOT NULL DEFAULT TRUE,
    show_time BOOLEAN NOT NULL DEFAULT TRUE,
    companions_allowed BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE guests (
    id INT AUTO_INCREMENT PRIMARY KEY,
    event_id INT NOT NULL,
    name VARCHAR(50) NOT NULL,
    phone VARCHAR(15) NOT NULL,
    rsvp ENUM('PENDING', 'ATTENDING', 'NOT_ATTENDING') NOT NULL DEFAULT 'PENDING',
    companions INT NOT NULL DEFAULT 0,
    UNIQUE (event_id, phone)
);

CREATE TABLE seating_plans (
    event_id INT PRIMARY KEY,
    published BOOLEAN NOT NULL DEFAULT FALSE
);

-- the tables of a seating plan (class Table)
CREATE TABLE seating_tables (
    event_id INT NOT NULL,
    number INT NOT NULL,
    seats INT NOT NULL,
    x DOUBLE NOT NULL DEFAULT 0,
    y DOUBLE NOT NULL DEFAULT 0,
    PRIMARY KEY (event_id, number),
    FOREIGN KEY (event_id) REFERENCES seating_plans(event_id)
);

-- which guest sits at which table (SeatingPlan.tableOfGuest)
CREATE TABLE seat_assignments (
    event_id INT NOT NULL,
    guest_id INT PRIMARY KEY,
    table_number INT NOT NULL,
    FOREIGN KEY (event_id) REFERENCES seating_plans(event_id),
    FOREIGN KEY (guest_id) REFERENCES guests(id)
);

-- Example data for event 5 (Dana's event, the same event the negotiation screen uses)
INSERT INTO guest_pages (event_id, link_token, welcome_text) VALUES
    (5, 'DANA2027', 'נשמח לראותכם חוגגים איתנו!');
INSERT INTO seating_plans (event_id) VALUES (5);
INSERT INTO seating_tables (event_id, number, seats) VALUES
    (5, 1, 4),
    (5, 2, 8);
INSERT INTO guests (event_id, name, phone, rsvp, companions) VALUES
    (5, 'מיכל אברהם', '052-1111111', 'ATTENDING', 1),
    (5, 'יוסי כהן', '052-2222222', 'ATTENDING', 3),
    (5, 'רונית בן דוד', '052-3333333', 'PENDING', 0),
    (5, 'סמיר חורי', '052-4444444', 'NOT_ATTENDING', 0);
