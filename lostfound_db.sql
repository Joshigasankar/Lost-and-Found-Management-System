create database lostfound;
use lostfound;

create table users (
    username VARCHAR(50) NOT NULL,
    password VARCHAR(50) NOT NULL
);
select*from users;
INSERT INTO users (username, password) 
VALUES 
('admin', 'admin'), 
('user1', 'password1'), 
('user2', 'password2');


create table if not exists lost_items (
    id int auto_increment primary key,
    item_name varchar(100) not null,
    item_category varchar(50) not null check (item_category in ('bag', 'wallet', 'clothing', 'id', 'keys', 'accessories', 'others')),
    brand varchar(100),
    color varchar(50),
    features varchar(255),
    description text,
    date_lost date not null,
    location_lost varchar(255) not null,
    reporter_name varchar(100) not null,
    mobile_no varchar(10) not null check (length(mobile_no) = 10 and mobile_no regexp '^[0-9]+$'),
    email varchar(100) not null
);

CREATE TABLE IF NOT EXISTS found_items (
    id INT AUTO_INCREMENT PRIMARY KEY,
    item_name VARCHAR(100) NOT NULL,
    item_category VARCHAR(50) NOT NULL CHECK (item_category IN ('bag', 'wallet', 'clothing', 'id', 'keys', 'accessories', 'others')),
    brand VARCHAR(100),
    color VARCHAR(50),
    features VARCHAR(255),
    description TEXT,
    date_found DATE NOT NULL,
    location_found VARCHAR(255) NOT NULL,
    finder_name VARCHAR(100) NOT NULL,
    mobile_no VARCHAR(10) NOT NULL CHECK (LENGTH(mobile_no) = 10 AND mobile_no REGEXP '^[0-9]+$'),
    email VARCHAR(100) NOT NULL
);

ALTER TABLE lost_items
  ADD COLUMN status ENUM('open','recovered')
    NOT NULL
    DEFAULT 'open';
    
ALTER TABLE found_items
  ADD COLUMN status ENUM('open','returned')
    NOT NULL
    DEFAULT 'open';

use lostfound;
select*from lost_items;
select*from found_items;

USE lostfound;
DELIMITER $$

-- 1) BEFORE inserting into found_items: if there's an open lost_items match, mark this found row as 'returned'
CREATE TRIGGER before_found_insert
BEFORE INSERT ON found_items
FOR EACH ROW
BEGIN
  IF EXISTS (
    SELECT 1
      FROM lost_items
     WHERE status       = 'open'
       AND item_category = NEW.item_category
       AND brand         = NEW.brand
       AND color         = NEW.color
       AND description   = NEW.description
  ) THEN
    SET NEW.status = 'returned';
  END IF;
END$$

-- 2) AFTER inserting into found_items: update matching lost_items to 'recovered'
CREATE TRIGGER after_found_insert
AFTER INSERT ON found_items
FOR EACH ROW
BEGIN
  UPDATE lost_items
     SET status = 'recovered'
   WHERE status       = 'open'
     AND item_category = NEW.item_category
     AND brand         = NEW.brand
     AND color         = NEW.color
     AND description   = NEW.description;
END$$

-- 3) BEFORE inserting into lost_items: if there's an open found_items match, mark this lost row as 'recovered'
CREATE TRIGGER before_lost_insert
BEFORE INSERT ON lost_items
FOR EACH ROW
BEGIN
  IF EXISTS (
    SELECT 1
      FROM found_items
     WHERE status       = 'open'
       AND item_category = NEW.item_category
       AND brand         = NEW.brand
       AND color         = NEW.color
       AND description   = NEW.description
  ) THEN
    SET NEW.status = 'recovered';
  END IF;
END$$

-- 4) AFTER inserting into lost_items: update matching found_items to 'returned'
CREATE TRIGGER after_lost_insert
AFTER INSERT ON lost_items
FOR EACH ROW
BEGIN
  UPDATE found_items
     SET status = 'returned'
   WHERE status       = 'open'
     AND item_category = NEW.item_category
     AND brand         = NEW.brand
     AND color         = NEW.color
     AND description   = NEW.description;
END$$

DELIMITER ;

DROP TRIGGER IF EXISTS before_found_insert;
DROP TRIGGER IF EXISTS after_found_insert;
DROP TRIGGER IF EXISTS before_lost_insert;
DROP TRIGGER IF EXISTS after_lost_insert;
truncate lost_items;




