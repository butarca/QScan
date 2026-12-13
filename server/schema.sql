-- Deletes all data. Run through "npm run seed". Described in docs/SPECIFIKACIJA.md, 6.2. All times are UTC.

DROP TABLE IF EXISTS tasks, scans, packages, sessions, users;

CREATE TABLE users (
  id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  name VARCHAR(100) NOT NULL,
  password_hash VARCHAR(255) NOT NULL
);

CREATE TABLE sessions (
  token_hash CHAR(64) PRIMARY KEY,
  user_id INT NOT NULL REFERENCES users (id),
  expires_at DATETIME NOT NULL
);

CREATE TABLE packages (
  id VARCHAR(32) PRIMARY KEY,
  date DATE,
  note VARCHAR(255)
);

CREATE TABLE scans (
  id INT AUTO_INCREMENT PRIMARY KEY,
  package_id VARCHAR(32) NOT NULL REFERENCES packages (id),
  user_id INT NOT NULL REFERENCES users (id),
  scanned_at DATETIME NOT NULL
);

CREATE TABLE tasks (
  id INT AUTO_INCREMENT PRIMARY KEY,
  package_id VARCHAR(32) NOT NULL REFERENCES packages (id),
  step TINYINT NOT NULL CHECK (step >= 1),
  type ENUM ('INSPECT', 'MOVE', 'SHIP') NOT NULL,
  location VARCHAR(50),
  due_at DATETIME,
  assigned_to INT REFERENCES users (id),
  completed_at DATETIME,
  completed_scan_id INT REFERENCES scans (id),
  UNIQUE (package_id, step),
  CONSTRAINT move_needs_location CHECK (type <> 'MOVE' OR (location IS NOT NULL AND location <> '')),
  CONSTRAINT completed_together CHECK ((completed_at IS NULL) = (completed_scan_id IS NULL))
);
