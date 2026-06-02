DROP TABLE IF EXISTS operation_logs;
DROP TABLE IF EXISTS inventory_items;
DROP TABLE IF EXISTS inventory_tasks;
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS asset_status_events;
DROP TABLE IF EXISTS scrap_records;
DROP TABLE IF EXISTS repair_orders;
DROP TABLE IF EXISTS borrow_records;
DROP TABLE IF EXISTS borrow_applications;
DROP TABLE IF EXISTS assets;
DROP TABLE IF EXISTS asset_locations;
DROP TABLE IF EXISTS asset_categories;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS roles;

CREATE TABLE roles (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(32) NOT NULL UNIQUE,
  name VARCHAR(64) NOT NULL
);

CREATE TABLE users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  password VARCHAR(128) NOT NULL,
  real_name VARCHAR(50) NOT NULL,
  phone VARCHAR(20),
  email VARCHAR(100),
  role_code VARCHAR(32) NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE asset_categories (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(80) NOT NULL UNIQUE,
  description VARCHAR(255),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE asset_locations (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL UNIQUE,
  building VARCHAR(100),
  room VARCHAR(50),
  manager VARCHAR(50),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE assets (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  asset_code VARCHAR(60) NOT NULL UNIQUE,
  asset_name VARCHAR(120) NOT NULL,
  category_id BIGINT NOT NULL,
  brand_model VARCHAR(120),
  purchase_date DATE,
  asset_value DECIMAL(12,2) NOT NULL DEFAULT 0,
  location_id BIGINT NOT NULL,
  manager_id BIGINT,
  status VARCHAR(32) NOT NULL DEFAULT 'AVAILABLE',
  health_score INT NOT NULL DEFAULT 100,
  description VARCHAR(500),
  borrow_count INT NOT NULL DEFAULT 0,
  repair_count INT NOT NULL DEFAULT 0,
  qr_code VARCHAR(120),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_asset_category FOREIGN KEY (category_id) REFERENCES asset_categories(id),
  CONSTRAINT fk_asset_location FOREIGN KEY (location_id) REFERENCES asset_locations(id)
);

CREATE TABLE borrow_applications (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  asset_id BIGINT NOT NULL,
  applicant_id BIGINT NOT NULL,
  start_date DATE NOT NULL,
  expected_return_date DATE NOT NULL,
  reason VARCHAR(500) NOT NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
  approver_id BIGINT,
  approve_comment VARCHAR(500),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  approved_at TIMESTAMP NULL,
  CONSTRAINT fk_application_asset FOREIGN KEY (asset_id) REFERENCES assets(id),
  CONSTRAINT fk_application_applicant FOREIGN KEY (applicant_id) REFERENCES users(id)
);

CREATE TABLE borrow_records (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  application_id BIGINT,
  asset_id BIGINT NOT NULL,
  borrower_id BIGINT NOT NULL,
  borrow_date DATE NOT NULL,
  expected_return_date DATE NOT NULL,
  actual_return_date DATE,
  return_requested_at TIMESTAMP NULL,
  return_status VARCHAR(32) NOT NULL DEFAULT 'BORROWING',
  overdue_days INT NOT NULL DEFAULT 0,
  check_result VARCHAR(32),
  damage_description VARCHAR(500),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_record_application FOREIGN KEY (application_id) REFERENCES borrow_applications(id),
  CONSTRAINT fk_record_asset FOREIGN KEY (asset_id) REFERENCES assets(id),
  CONSTRAINT fk_record_borrower FOREIGN KEY (borrower_id) REFERENCES users(id)
);

CREATE TABLE repair_orders (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  asset_id BIGINT NOT NULL,
  reporter_id BIGINT NOT NULL,
  repairer_id BIGINT,
  source_type VARCHAR(32) NOT NULL DEFAULT 'MANUAL',
  problem_description VARCHAR(500) NOT NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
  repair_result VARCHAR(500),
  repair_cost DECIMAL(12,2) NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  completed_at TIMESTAMP NULL,
  CONSTRAINT fk_repair_asset FOREIGN KEY (asset_id) REFERENCES assets(id),
  CONSTRAINT fk_repair_reporter FOREIGN KEY (reporter_id) REFERENCES users(id)
);

CREATE TABLE scrap_records (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  asset_id BIGINT NOT NULL,
  applicant_id BIGINT NOT NULL,
  approver_id BIGINT,
  reason VARCHAR(500) NOT NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
  result_comment VARCHAR(500),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  approved_at TIMESTAMP NULL,
  CONSTRAINT fk_scrap_asset FOREIGN KEY (asset_id) REFERENCES assets(id),
  CONSTRAINT fk_scrap_applicant FOREIGN KEY (applicant_id) REFERENCES users(id)
);

CREATE TABLE operation_logs (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  operator_id BIGINT,
  module VARCHAR(60) NOT NULL,
  action VARCHAR(60) NOT NULL,
  target_id BIGINT,
  detail VARCHAR(500),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE asset_status_events (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  asset_id BIGINT NOT NULL,
  operator_id BIGINT,
  event_type VARCHAR(60) NOT NULL,
  old_status VARCHAR(32),
  new_status VARCHAR(32),
  description VARCHAR(500),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_event_asset FOREIGN KEY (asset_id) REFERENCES assets(id),
  CONSTRAINT fk_event_operator FOREIGN KEY (operator_id) REFERENCES users(id)
);

CREATE TABLE notifications (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  title VARCHAR(120) NOT NULL,
  content VARCHAR(500) NOT NULL,
  type VARCHAR(32) NOT NULL DEFAULT 'INFO',
  read_flag BOOLEAN NOT NULL DEFAULT FALSE,
  target_type VARCHAR(60),
  target_id BIGINT,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE inventory_tasks (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(120) NOT NULL,
  location_id BIGINT,
  status VARCHAR(32) NOT NULL DEFAULT 'OPEN',
  creator_id BIGINT NOT NULL,
  remark VARCHAR(500),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  completed_at TIMESTAMP NULL,
  CONSTRAINT fk_inventory_location FOREIGN KEY (location_id) REFERENCES asset_locations(id),
  CONSTRAINT fk_inventory_creator FOREIGN KEY (creator_id) REFERENCES users(id)
);

CREATE TABLE inventory_items (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  task_id BIGINT NOT NULL,
  asset_id BIGINT NOT NULL,
  check_status VARCHAR(32) NOT NULL DEFAULT 'UNCHECKED',
  actual_location_id BIGINT,
  description VARCHAR(500),
  checked_by BIGINT,
  checked_at TIMESTAMP NULL,
  CONSTRAINT fk_inventory_item_task FOREIGN KEY (task_id) REFERENCES inventory_tasks(id),
  CONSTRAINT fk_inventory_item_asset FOREIGN KEY (asset_id) REFERENCES assets(id),
  CONSTRAINT fk_inventory_item_location FOREIGN KEY (actual_location_id) REFERENCES asset_locations(id),
  CONSTRAINT fk_inventory_item_checker FOREIGN KEY (checked_by) REFERENCES users(id)
);
