-- Gym Membership System — schema + seed data
CREATE DATABASE IF NOT EXISTS gms CHARACTER SET utf8mb4;
USE gms;

CREATE TABLE member (
  id INT AUTO_INCREMENT PRIMARY KEY,
  full_name VARCHAR(100) NOT NULL,
  email VARCHAR(120) UNIQUE,
  phone VARCHAR(30),
  date_of_birth DATE,
  join_date DATE NOT NULL,
  status ENUM('ACTIVE','INACTIVE','EXPIRED') NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE plan (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(60) NOT NULL,
  duration_months INT NOT NULL,
  price DECIMAL(10,2) NOT NULL,
  description VARCHAR(255)
);

CREATE TABLE membership (
  id INT AUTO_INCREMENT PRIMARY KEY,
  member_id INT NOT NULL,
  plan_id INT NOT NULL,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  status ENUM('ACTIVE','EXPIRED','CANCELLED') NOT NULL DEFAULT 'ACTIVE',
  FOREIGN KEY (member_id) REFERENCES member(id) ON DELETE CASCADE,
  FOREIGN KEY (plan_id)   REFERENCES plan(id)
);

CREATE TABLE payment (
  id INT AUTO_INCREMENT PRIMARY KEY,
  membership_id INT NOT NULL,
  amount DECIMAL(10,2) NOT NULL,
  payment_date DATE NOT NULL,
  method ENUM('CASH','CARD','TRANSFER','ONLINE') NOT NULL DEFAULT 'CASH',
  status ENUM('PAID','PENDING','REFUNDED') NOT NULL DEFAULT 'PAID',
  FOREIGN KEY (membership_id) REFERENCES membership(id) ON DELETE CASCADE
);

CREATE TABLE trainer (
  id INT AUTO_INCREMENT PRIMARY KEY,
  full_name VARCHAR(100) NOT NULL,
  specialization VARCHAR(80),
  phone VARCHAR(30),
  email VARCHAR(120)
);

CREATE TABLE gym_class (
  id INT AUTO_INCREMENT PRIMARY KEY,
  trainer_id INT,
  name VARCHAR(80) NOT NULL,
  capacity INT NOT NULL DEFAULT 20,
  schedule_time DATETIME NOT NULL,
  FOREIGN KEY (trainer_id) REFERENCES trainer(id) ON DELETE SET NULL
);

CREATE TABLE booking (
  id INT AUTO_INCREMENT PRIMARY KEY,
  member_id INT NOT NULL,
  class_id INT NOT NULL,
  booking_date DATETIME NOT NULL,
  status ENUM('BOOKED','ATTENDED','CANCELLED') NOT NULL DEFAULT 'BOOKED',
  FOREIGN KEY (member_id) REFERENCES member(id) ON DELETE CASCADE,
  FOREIGN KEY (class_id)  REFERENCES gym_class(id) ON DELETE CASCADE
);

CREATE TABLE attendance (
  id INT AUTO_INCREMENT PRIMARY KEY,
  member_id INT NOT NULL,
  check_in DATETIME NOT NULL,
  check_out DATETIME NULL,
  FOREIGN KEY (member_id) REFERENCES member(id) ON DELETE CASCADE
);

CREATE TABLE user_account (
  id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  password_hash VARCHAR(160) NOT NULL,
  role ENUM('ADMIN','STAFF','TRAINER','MEMBER') NOT NULL,
  member_id INT NULL,
  FOREIGN KEY (member_id) REFERENCES member(id) ON DELETE CASCADE
);

-- ---------- seed data ----------

INSERT INTO plan (name, duration_months, price, description) VALUES
 ('Monthly', 1, 30.00, 'Rolling one-month access'),
 ('Quarterly', 3, 80.00, 'Three months, discounted'),
 ('Annual', 12, 280.00, 'Best value, full year');

INSERT INTO member (full_name, email, phone, date_of_birth, join_date, status)
VALUES ('Dara Sok', 'dara@example.com', '012345678', '1995-04-12', CURDATE(), 'ACTIVE');

INSERT INTO trainer (full_name, specialization, phone, email) VALUES
 ('Chanthy Rin', 'Strength & conditioning', '011223344', 'chanthy@example.com'),
 ('Maya Lopez', 'Yoga & mobility', '099887766', 'maya@example.com');

INSERT INTO gym_class (trainer_id, name, capacity, schedule_time) VALUES
 (1, 'Morning HIIT', 15, DATE_ADD(CURDATE(), INTERVAL 1 DAY) + INTERVAL 7 HOUR),
 (2, 'Sunset Yoga', 20, DATE_ADD(CURDATE(), INTERVAL 1 DAY) + INTERVAL 18 HOUR);

-- Run com.gms.util.PasswordUtil (it has a main) and paste the printed hashes below.
-- admin / admin123 ; dara / member123
INSERT INTO user_account (username, password_hash, role, member_id) VALUES
 ('admin', 'REPLACE_ME_ADMIN', 'ADMIN', NULL),
 ('dara',  'REPLACE_ME_MEMBER', 'MEMBER', 1);
