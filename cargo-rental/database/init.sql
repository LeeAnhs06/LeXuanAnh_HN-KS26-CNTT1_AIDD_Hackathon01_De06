-- Reset the whole database (also removes tables you created yourself), then reload sample data.
-- Stop the backend before running this file, start it again afterwards.
DROP DATABASE IF EXISTS cargo_db;
CREATE DATABASE cargo_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE cargo_db;

CREATE TABLE cars (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  car_type VARCHAR(10) NOT NULL,
  daily_rate INT NOT NULL
);

CREATE TABLE bookings (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  car_id BIGINT NOT NULL,
  customer_name VARCHAR(100) NOT NULL,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  rental_fee INT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'BOOKED',
  extension_count INT NOT NULL DEFAULT 0,
  extension_fee INT NOT NULL DEFAULT 0,
  late_fee INT NOT NULL DEFAULT 0,
  km_driven INT NOT NULL DEFAULT 0,
  extra_km_fee INT NOT NULL DEFAULT 0,
  service_fee INT NOT NULL DEFAULT 0,
  total_amount INT NOT NULL DEFAULT 0,
  returned_date DATE NULL,
  return_time VARCHAR(5) NULL,
  CONSTRAINT fk_bookings_car FOREIGN KEY (car_id) REFERENCES cars(id)
);

-- Default system date (CARGO_TODAY): 2026-12-18

INSERT INTO cars (id, name, car_type, daily_rate) VALUES
  (1, 'Toyota Vios', 'SEDAN', 700000),
  (2, 'Honda City', 'SEDAN', 750000),
  (3, 'Mazda 3', 'SEDAN', 850000),
  (4, 'Toyota Fortuner', 'SUV', 1200000),
  (5, 'Hyundai Tucson', 'SUV', 1000000),
  (6, 'Mitsubishi Xpander', 'MPV', 800000),
  (7, 'Kia Carnival', 'MPV', 1500000),
  (8, 'Ford Everest', 'SUV', 1300000);

INSERT INTO bookings (id, car_id, customer_name, start_date, end_date, rental_fee, status, extension_count, extension_fee, late_fee, km_driven, extra_km_fee, service_fee, total_amount, returned_date, return_time) VALUES
  ( 1, 1, 'Nguyen Van An', '2026-12-18', '2026-12-20', 2100000, 'BOOKED', 0, 0, 0, 0, 0, 0, 0, NULL, NULL),
  ( 2, 2, 'Tran Thi Bich', '2026-12-19', '2026-12-21', 2250000, 'BOOKED', 0, 0, 0, 0, 0, 0, 0, NULL, NULL),
  ( 3, 3, 'Le Hoang Nam', '2026-12-17', '2026-12-20', 3400000, 'BOOKED', 0, 0, 0, 0, 0, 0, 0, NULL, NULL),
  ( 4, 4, 'Pham Minh Duc', '2026-12-15', '2026-12-18', 4800000, 'ON_TRIP', 0, 0, 0, 0, 0, 0, 0, NULL, NULL),
  ( 5, 4, 'Vo Thu Ha', '2026-12-21', '2026-12-23', 3600000, 'BOOKED', 0, 0, 0, 0, 0, 0, 0, NULL, NULL),
  ( 6, 5, 'Dang Quoc Huy', '2026-12-14', '2026-12-17', 4000000, 'ON_TRIP', 0, 0, 0, 0, 0, 0, 0, NULL, NULL),
  ( 7, 6, 'Bui Lan Anh', '2026-12-10', '2026-12-14', 4000000, 'ON_TRIP', 0, 0, 0, 0, 0, 0, 0, NULL, NULL),
  ( 8, 6, 'Hoang Gia Bao', '2026-12-20', '2026-12-23', 3200000, 'BOOKED', 0, 0, 0, 0, 0, 0, 0, NULL, NULL),
  ( 9, 7, 'Ngo Thanh Tung', '2026-12-16', '2026-12-22', 4500000, 'ON_TRIP', 3, 6000000, 0, 0, 0, 0, 0, NULL, NULL),
  (10, 8, 'Do Khanh Linh', '2026-12-15', '2026-12-17', 3900000, 'BOOKED', 0, 0, 0, 0, 0, 0, 0, NULL, NULL),
  (11, 2, 'Ly Minh Chau', '2026-12-08', '2026-12-11', 3000000, 'CANCELLED', 0, 0, 0, 0, 0, 0, 0, NULL, NULL),
  (12, 3, 'Trinh Bao Ngoc', '2026-12-22', '2026-12-26', 4250000, 'BOOKED', 0, 0, 0, 0, 0, 0, 0, NULL, NULL),
  (13, 5, 'Mai Anh Khoa', '2026-12-20', '2026-12-25', 4000000, 'BOOKED', 1, 2000000, 0, 0, 0, 0, 0, NULL, NULL),
  (14, 8, 'Cao Thi Thu', '2026-12-20', '2026-12-23', 5200000, 'BOOKED', 0, 0, 0, 0, 0, 0, 0, NULL, NULL),
  (15, 1, 'Phan Duc Minh', '2026-11-03', '2026-11-05', 2100000, 'RETURNED', 0, 0, 0, 600, 0, 84000, 2184000, '2026-11-05', '10:00'),
  (16, 4, 'Ta Ngoc Lan', '2026-11-10', '2026-11-14', 6000000, 'RETURNED', 0, 0, 3600000, 1400, 600000, 408000, 10608000, '2026-11-16', '15:00'),
  (17, 6, 'Duong Van Hai', '2026-11-20', '2026-11-22', 2400000, 'RETURNED', 0, 0, 0, 700, 0, 96000, 2496000, '2026-11-22', '17:45'),
  (18, 7, 'Kieu My Duyen', '2026-11-27', '2026-11-30', 6000000, 'RETURNED', 0, 0, 2250000, 900, 0, 330000, 8580000, '2026-12-01', '09:30'),
  (19, 2, 'Lam Quang Vinh', '2026-12-01', '2026-12-05', 2250000, 'RETURNED', 1, 1500000, 0, 1100, 0, 150000, 3900000, '2026-12-05', '16:00'),
  (20, 5, 'Ha Thanh Tam', '2026-12-05', '2026-12-07', 3000000, 'RETURNED', 0, 0, 1500000, 800, 200000, 188000, 4888000, '2026-12-08', '11:00'),
  (21, 3, 'Quach Bao Tran', '2026-11-26', '2026-11-30', 4250000, 'RETURNED', 0, 0, 0, 1300, 200000, 178000, 4628000, '2026-11-30', '18:00'),
  (22, 8, 'Chu Van Kien', '2026-12-25', '2026-12-27', 3900000, 'CANCELLED', 0, 0, 0, 0, 0, 0, 0, NULL, NULL);
