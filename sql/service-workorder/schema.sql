CREATE TABLE production_slot(id BIGINT AUTO_INCREMENT PRIMARY KEY,line VARCHAR(20),work_date DATE,capacity INT,used INT DEFAULT 0,CHECK(used>=0 AND used<=capacity),UNIQUE(line,work_date));
CREATE TABLE work_order(id VARCHAR(80) PRIMARY KEY,dealer_id BIGINT,template_code VARCHAR(30),specification_json CLOB,state VARCHAR(30),price DECIMAL(18,2),lead_time INT,delivery_date DATE,deposit DECIMAL(18,2),quote_expiry TIMESTAMP,detail_json CLOB,idempotency VARCHAR(100) UNIQUE,operation_id VARCHAR(100),amendments INT DEFAULT 0,cutting BOOLEAN DEFAULT FALSE,line VARCHAR(20),work_date DATE,hold_expiry TIMESTAMP,capacity_bound BOOLEAN DEFAULT FALSE,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP);
CREATE INDEX order_state_delivery ON work_order(state,delivery_date);
CREATE TABLE order_material(id BIGINT AUTO_INCREMENT PRIMARY KEY,order_id VARCHAR(80),material_batch_code VARCHAR(50),quantity DECIMAL(18,3),state VARCHAR(30),UNIQUE(order_id,material_batch_code));
CREATE TABLE milestone(id BIGINT AUTO_INCREMENT PRIMARY KEY,order_id VARCHAR(80),type VARCHAR(40),stamped_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,owner VARCHAR(80),note VARCHAR(1000));
CREATE TABLE quote(id VARCHAR(80) PRIMARY KEY,dealer_id BIGINT,specification_json CLOB,detail_json CLOB,expires_at TIMESTAMP);

CREATE TABLE rework_slot(id BIGINT AUTO_INCREMENT PRIMARY KEY,order_id VARCHAR(80),slot_id BIGINT,state VARCHAR(20) DEFAULT 'BOOKED',manufacturing_value DECIMAL(18,2) DEFAULT 0);
