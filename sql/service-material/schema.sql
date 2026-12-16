CREATE TABLE material_batch(code VARCHAR(50) PRIMARY KEY, material_code VARCHAR(40),batch VARCHAR(40),colour_code VARCHAR(30),intake_date DATE,quantity DECIMAL(18,3) CHECK(quantity>=0),reserved DECIMAL(18,3) DEFAULT 0 CHECK(reserved>=0),state VARCHAR(30), CHECK(quantity>=reserved));
CREATE INDEX material_lookup ON material_batch(material_code,quantity);
CREATE TABLE reservation(operation_id VARCHAR(100),batch_code VARCHAR(50),quantity DECIMAL(18,3),state VARCHAR(30),PRIMARY KEY(operation_id,batch_code));
CREATE TABLE movement(id BIGINT AUTO_INCREMENT PRIMARY KEY,operation_id VARCHAR(100),batch_code VARCHAR(50),quantity DECIMAL(18,3),kind VARCHAR(30),created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP);
