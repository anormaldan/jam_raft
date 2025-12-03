CREATE DATABASE IF NOT EXISTS jamraft_db;
USE jamraft_db;

CREATE TABLE IF NOT EXISTS User (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    salt VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS MediaFile (
    file_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    filename VARCHAR(255) NOT NULL,
    server_path VARCHAR(500) NOT NULL,
    type VARCHAR(10) NOT NULL,
    FOREIGN KEY (user_id) REFERENCES User(user_id)
);

CREATE TABLE IF NOT EXISTS RaftQueue (
    log_index INT AUTO_INCREMENT PRIMARY KEY,
    file_id INT NOT NULL,
    leader_id INT NOT NULL,
    status VARCHAR(20) DEFAULT 'pending',
    FOREIGN KEY (file_id) REFERENCES MediaFile(file_id)
);
