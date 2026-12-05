-- Run once as a MySQL administrator. This is the local development account.
CREATE DATABASE IF NOT EXISTS gamequest CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS 'gamequest_app'@'localhost' IDENTIFIED BY 'gamequest_dev';
GRANT SELECT, INSERT, UPDATE, DELETE ON gamequest.* TO 'gamequest_app'@'localhost';
