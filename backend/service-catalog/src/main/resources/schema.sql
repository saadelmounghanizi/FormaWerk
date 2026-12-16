CREATE TABLE template(code VARCHAR(30) PRIMARY KEY,name VARCHAR(120),name_zh VARCHAR(120),family VARCHAR(30),length DECIMAL(10,2),width DECIMAL(10,2),height DECIMAL(10,2),base_price DECIMAL(18,2),status VARCHAR(20));
CREATE TABLE option_group(id VARCHAR(60) PRIMARY KEY,template_code VARCHAR(30),name VARCHAR(60),required BOOLEAN);
CREATE TABLE option_item(id VARCHAR(80) PRIMARY KEY,group_id VARCHAR(60),label VARCHAR(80),label_zh VARCHAR(80),premium DECIMAL(18,2),material_code VARCHAR(40),compatible_with VARCHAR(200));
CREATE TABLE bom_line(id BIGINT AUTO_INCREMENT PRIMARY KEY,template_code VARCHAR(30),material_code VARCHAR(40),quantity DECIMAL(18,3),unit VARCHAR(20),waste_percent DECIMAL(8,2));
