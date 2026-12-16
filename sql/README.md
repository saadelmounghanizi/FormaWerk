# Database initialization
Each service runs its own in-memory H2 database in MySQL compatibility mode. No MySQL server, manual CREATE DATABASE, or external cache is required. Do not import these scripts into a shared database. Canonical schemas are backend/service-*/src/main/resources/schema.sql; copies here are for review.

Spring initializes schemas at service startup. Java ApplicationRunner code creates seed data: Accounts.java, Catalog.java, Stock.java and Orders.java. These are the canonical seed sources. Data disappears when services stop. Restart the full system together. sql/formawerk.properties contains DEMO pricing and baseline business rules published to Nacos. All monetary amounts are DEMO CNY.
