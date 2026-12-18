-- =====================================================================
-- EventPlanner prototype - MySQL user for the server
-- Run ONCE in MySQL Workbench (as root), AFTER docs/vendors.sql.
-- The user name and password must match USER / PASSWORD in
-- server/src/main/java/com/eventplanner/server/VendorRepository.java
-- =====================================================================

CREATE USER IF NOT EXISTS 'eventplanner'@'localhost' IDENTIFIED BY 'Nabil101';
GRANT ALL PRIVILEGES ON eventplanner.* TO 'eventplanner'@'localhost';
