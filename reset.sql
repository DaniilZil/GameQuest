-- Run as a MySQL administrator to replace the Game Quest Tracker sample data.
USE gamequest;
DROP TABLE IF EXISTS quest_attempts;
DROP TABLE IF EXISTS quests;
DROP TABLE IF EXISTS app_users;

CREATE TABLE app_users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'USER') NOT NULL
) ENGINE=InnoDB;

CREATE TABLE quests (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    difficulty ENUM('EASY', 'MEDIUM', 'HARD') NOT NULL,
    passing_score INT NOT NULL CHECK (passing_score BETWEEN 1 AND 100),
    reward_points INT NOT NULL CHECK (reward_points >= 0)
) ENGINE=InnoDB;

CREATE TABLE quest_attempts (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    quest_id BIGINT NOT NULL,
    owner_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    score INT NOT NULL CHECK (score BETWEEN 0 AND 100),
    completed BIT(1) NOT NULL,
    FOREIGN KEY (quest_id) REFERENCES quests(id),
    FOREIGN KEY (owner_id) REFERENCES app_users(id),
    INDEX idx_quest_owner_completed (quest_id, owner_id, completed)
) ENGINE=InnoDB;

-- Demo logins: admin/admin1234, mina/mina1234, omar/omar1234.
START TRANSACTION;
INSERT INTO app_users (id, username, password_hash, role) VALUES
    (1, 'admin', '$2a$10$9PBeE/9zlB3/UNKsSqB2ze7roQd5Jf9na8f6YPtsf7Gth/fvd0Nna', 'ADMIN'),
    (2, 'mina', '$2a$10$V4.MqMnO5mwOztzro4pMEuM8ZiU/KUz1xxX.wLLap2UpX8oUEaPIS', 'USER'),
    (3, 'omar', '$2a$10$qekkI9Ki9rs1TKxG88bbpOpYQG/8aa.mWVuePZQv5tzZ9LbUesqV2', 'USER');

INSERT INTO quests (id, title, difficulty, passing_score, reward_points) VALUES
    (1, 'First Steps', 'EASY', 60, 50),
    (2, 'Logic Gate', 'MEDIUM', 75, 100),
    (3, 'Boss Tactics', 'HARD', 90, 200);

INSERT INTO quest_attempts (id, quest_id, owner_id, created_at, score, completed) VALUES
    (1, 1, 2, '2026-11-29 10:00:00', 85, 1),
    (2, 1, 2, '2026-11-29 09:00:00', 45, 0),
    (3, 2, 2, '2026-11-29 11:00:00', 50, 0),
    (4, 3, 2, '2026-11-29 12:00:00', 70, 0),
    (5, 1, 3, '2026-11-29 09:30:00', 40, 0),
    (6, 2, 3, '2026-11-29 10:30:00', 80, 1),
    (7, 3, 3, '2026-11-29 11:30:00', 95, 1);
COMMIT;
