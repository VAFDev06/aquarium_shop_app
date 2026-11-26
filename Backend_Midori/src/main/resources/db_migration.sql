-- ==============================
-- DB MIGRATION for Hotel + Staff
-- ==============================

-- 1. Create hotels table (if not exists)
CREATE TABLE IF NOT EXISTS hotels (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    address TEXT,
    logo VARCHAR(255),
    active_status TINYINT DEFAULT 1,
    created_at DATETIME DEFAULT NOW(),
    updated_at DATETIME DEFAULT NULL
);

-- 2. Insert sample hotels
INSERT IGNORE INTO hotels (id, name, address, logo, active_status)
VALUES
    (1, 'InterContinental Resort', '123 Beach Road, Da Nang', NULL, 1),
    (2, 'Hyatt Regency', '5 Trường Sa, Da Nang', NULL, 1);

-- 3. Alter address table: drop old columns, add new ones
ALTER TABLE address
    DROP COLUMN IF EXISTS proviceId,
    DROP COLUMN IF EXISTS wardId,
    DROP COLUMN IF EXISTS streetDetail;

ALTER TABLE address
    ADD COLUMN IF NOT EXISTS hotel_id INT DEFAULT NULL,
    ADD COLUMN IF NOT EXISTS room_number VARCHAR(50) DEFAULT NULL,
    ADD COLUMN IF NOT EXISTS guest_name VARCHAR(255) DEFAULT NULL;

-- Add FK (optional, may fail if data doesn't match)
-- ALTER TABLE address ADD CONSTRAINT fk_address_hotel FOREIGN KEY (hotel_id) REFERENCES hotels(id);

-- 4. Alter orders table: add staff_id column
ALTER TABLE orders
    ADD COLUMN IF NOT EXISTS staff_id INT DEFAULT NULL;

-- 5. Seed ROLE_STAFF into roles table
INSERT IGNORE INTO roles (name, created_at)
SELECT 'ROLE_STAFF', NOW()
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE name = 'ROLE_STAFF');

-- 6. Seed ROLE_ADMIN into roles table  
INSERT IGNORE INTO roles (name, created_at)
SELECT 'ROLE_ADMIN', NOW()
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE name = 'ROLE_ADMIN');

-- 7. Seed ROLE_USER into roles table
INSERT IGNORE INTO roles (name, created_at)
SELECT 'ROLE_USER', NOW()
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE name = 'ROLE_USER');
