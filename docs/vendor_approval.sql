-- PB-05 (approving vendors): adds the REJECTED status to an existing vendors table.
-- Run ONCE in MySQL Workbench if you created the database before this change.
-- It keeps all your data. A new database does not need it (vendors.sql already has REJECTED).
USE eventplanner;

ALTER TABLE vendors
    MODIFY status ENUM('PENDING_APPROVAL', 'APPROVED', 'BLOCKED', 'REJECTED') NOT NULL;
