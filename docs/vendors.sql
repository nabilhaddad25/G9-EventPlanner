-- =====================================================================
-- EventPlanner prototype - MySQL schema + seed data for the REAL server
-- Same 12 vendors as the mock server (mock-server/.../SeedData.java).
-- Run in MySQL Workbench, or:  mysql -u root -p < vendors.sql
-- =====================================================================

CREATE DATABASE IF NOT EXISTS eventplanner
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;   -- utf8mb4 is required for Hebrew text

USE eventplanner;

DROP TABLE IF EXISTS vendors;

CREATE TABLE vendors (
    id            INT           NOT NULL PRIMARY KEY,
    name          VARCHAR(100)  NOT NULL,
    service_types VARCHAR(100)  NOT NULL,            -- ServiceType enum names, comma separated, e.g. 'EVENT_HALL,CATERING'
    city          VARCHAR(60)   NOT NULL,
    status        ENUM('PENDING_APPROVAL', 'APPROVED', 'BLOCKED', 'REJECTED') NOT NULL,  -- VendorStatus enum names
    sponsored     BOOLEAN       NOT NULL DEFAULT FALSE,
    rating        DECIMAL(2,1)  NOT NULL DEFAULT 0.0, -- 0.0 = no rating yet
    contact_name  VARCHAR(50)   NOT NULL,
    phone         VARCHAR(15)   NOT NULL,             -- stored as 050-1234567 / 04-8123456
    email         VARCHAR(100)  NOT NULL,
    address       VARCHAR(100)  NOT NULL DEFAULT ''   -- optional, '' when empty
) ENGINE = InnoDB;

INSERT INTO vendors
    (id, name, service_types, city, status, sponsored, rating, contact_name, phone, email, address)
VALUES
    (10, 'דיג''יי אלון', 'DJ', 'חיפה', 'APPROVED', TRUE, 4.8, 'אלון לוי', '052-3456789', 'alon.dj@example.com', 'שדרות הנשיא 12, חיפה'),
    (11, 'דיג''יי רועי', 'DJ', 'חיפה', 'APPROVED', FALSE, 4.6, 'רועי כהן', '054-7788990', 'roy.dj@example.com', 'רחוב הרצל 40, חיפה'),
    (12, 'דיג''יי גיל', 'DJ', 'חיפה', 'PENDING_APPROVAL', FALSE, 0.0, 'גיל מזרחי', '050-1122334', 'gil.music@example.com', ''),
    (13, 'דיג''יי מאור', 'DJ', 'קריית ביאליק', 'BLOCKED', FALSE, 3.9, 'מאור דהן', '053-2233445', 'maor.dj@example.com', 'רחוב ירושלים 5, קריית ביאליק'),
    (14, 'גל סאונד DJ', 'DJ', 'חיפה', 'BLOCKED', FALSE, 5.0, 'גל אברהם', '058-6677889', 'galsound@example.com', 'רחוב הנמל 22, חיפה'),
    (20, 'צלם פלאש', 'PHOTOGRAPHER', 'תל אביב', 'APPROVED', TRUE, 4.4, 'דנה פרץ', '052-9988776', 'flash.photo@example.com', 'רחוב דיזנגוף 100, תל אביב'),
    (21, 'צלם אור', 'PHOTOGRAPHER', 'חיפה', 'APPROVED', FALSE, 4.5, 'אור שלום', '050-4455667', 'or.photo@example.com', 'רחוב מוריה 70, חיפה'),
    (22, 'פוטו-קליק', 'PHOTOGRAPHER', 'חיפה', 'APPROVED', FALSE, 4.7, 'נעמה ביטון', '054-1239876', 'photoclick@example.com', 'שדרות מוריה 15, חיפה'),
    (31, 'אולמי הכרמל', 'EVENT_HALL,CATERING', 'חיפה', 'APPROVED', FALSE, 4.6, 'יוסי חדד', '04-8123456', 'carmel.halls@example.com', 'דרך הים 8, חיפה'),
    (32, 'גן האורנים', 'EVENT_HALL', 'חיפה', 'APPROVED', TRUE, 4.9, 'מירב עזרא', '04-8345678', 'oranim.garden@example.com', 'דרך אבא חושי 200, חיפה'),
    (40, 'פרחי השרון', 'FLORIST', 'נתניה', 'APPROVED', FALSE, 4.3, 'שרון גולן', '09-8654321', 'sharon.flowers@example.com', 'רחוב סמילנסקי 3, נתניה'),
    (50, 'טעמים קייטרינג', 'CATERING', 'נצרת', 'APPROVED', FALSE, 4.8, 'סמיר חורי', '04-6012345', 'teamim.catering@example.com', 'רחוב פאולוס השישי 30, נצרת');

-- Queries the server needs:
--   GET_ALL_VENDORS        SELECT * FROM vendors ORDER BY id;
--   UPDATE_VENDOR_CONTACT  UPDATE vendors SET contact_name = ?, phone = ?, email = ?, address = ? WHERE id = ?;
--                          (use a PreparedStatement; 0 updated rows = vendor not found -> UPDATE_FAILED)
