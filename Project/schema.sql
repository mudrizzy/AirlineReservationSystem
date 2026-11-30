CREATE DATABASE IF NOT EXISTS airline_reservation CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE airline_reservation;

CREATE TABLE IF NOT EXISTS users (
  user_id INT AUTO_INCREMENT PRIMARY KEY,
  full_name VARCHAR(120) NOT NULL,
  email VARCHAR(160) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  role ENUM('customer','admin') NOT NULL DEFAULT 'customer',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS airports (
  airport_id INT AUTO_INCREMENT PRIMARY KEY,
  airport_code CHAR(3) NOT NULL UNIQUE,
  airport_name VARCHAR(140) NOT NULL,
  city VARCHAR(100) NOT NULL,
  country VARCHAR(100) NOT NULL
);
CREATE TABLE IF NOT EXISTS aircraft (
  aircraft_id INT AUTO_INCREMENT PRIMARY KEY,
  aircraft_model VARCHAR(100) NOT NULL,
  seat_capacity INT NOT NULL CHECK (seat_capacity > 0)
);
CREATE TABLE IF NOT EXISTS flights (
  flight_id INT AUTO_INCREMENT PRIMARY KEY,
  flight_number VARCHAR(20) NOT NULL UNIQUE,
  origin_airport_id INT NOT NULL,
  destination_airport_id INT NOT NULL,
  aircraft_id INT NOT NULL,
  base_fare DECIMAL(10,2) NOT NULL CHECK (base_fare >= 0),
  FOREIGN KEY (origin_airport_id) REFERENCES airports(airport_id),
  FOREIGN KEY (destination_airport_id) REFERENCES airports(airport_id),
  FOREIGN KEY (aircraft_id) REFERENCES aircraft(aircraft_id),
  CHECK (origin_airport_id <> destination_airport_id)
);
CREATE TABLE IF NOT EXISTS flight_instances (
  instance_id INT AUTO_INCREMENT PRIMARY KEY,
  flight_id INT NOT NULL,
  departure_at DATETIME NOT NULL,
  arrival_at DATETIME NOT NULL,
  status ENUM('scheduled','delayed','cancelled','completed') NOT NULL DEFAULT 'scheduled',
  FOREIGN KEY (flight_id) REFERENCES flights(flight_id),
  INDEX idx_departure (departure_at),
  CHECK (arrival_at > departure_at)
);
CREATE TABLE IF NOT EXISTS bookings (
  booking_id INT AUTO_INCREMENT PRIMARY KEY,
  booking_reference CHAR(8) NOT NULL UNIQUE,
  user_id INT NOT NULL,
  instance_id INT NOT NULL,
  total_fare DECIMAL(10,2) NOT NULL,
  status ENUM('confirmed','cancelled') NOT NULL DEFAULT 'confirmed',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(user_id),
  FOREIGN KEY (instance_id) REFERENCES flight_instances(instance_id),
  INDEX idx_user_bookings (user_id, created_at)
);
CREATE TABLE IF NOT EXISTS booking_passengers (
  passenger_id INT AUTO_INCREMENT PRIMARY KEY,
  booking_id INT NOT NULL,
  full_name VARCHAR(120) NOT NULL,
  seat_number VARCHAR(5) NOT NULL,
  FOREIGN KEY (booking_id) REFERENCES bookings(booking_id) ON DELETE CASCADE,
  UNIQUE KEY uq_booking_seat (booking_id, seat_number)
);
CREATE TABLE IF NOT EXISTS seat_assignments (
  assignment_id INT AUTO_INCREMENT PRIMARY KEY,
  instance_id INT NOT NULL,
  seat_number VARCHAR(5) NOT NULL,
  passenger_id INT NOT NULL UNIQUE,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  active_seat_number VARCHAR(5) GENERATED ALWAYS AS (CASE WHEN active = 1 THEN seat_number ELSE NULL END) STORED,
  FOREIGN KEY (instance_id) REFERENCES flight_instances(instance_id),
  FOREIGN KEY (passenger_id) REFERENCES booking_passengers(passenger_id) ON DELETE CASCADE,
  UNIQUE KEY uq_active_seat_per_flight (instance_id, active_seat_number)
);
CREATE TABLE IF NOT EXISTS payments (
  payment_id INT AUTO_INCREMENT PRIMARY KEY,
  booking_id INT NOT NULL,
  amount DECIMAL(10,2) NOT NULL,
  payment_status ENUM('simulated_paid','refunded','voided') NOT NULL DEFAULT 'simulated_paid',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (booking_id) REFERENCES bookings(booking_id)
);
