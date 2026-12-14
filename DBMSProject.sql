DROP DATABASE IF EXISTS dbmsproject;
CREATE DATABASE DBMSProject;
USE DBMSProject;

CREATE TABLE CUSTOMER (
    CID INT PRIMARY KEY,
    NAME VARCHAR(100),
    ADDRESS VARCHAR(255),
    EMAIL VARCHAR(254)
);
CREATE TABLE PLAN (
    PID INT PRIMARY KEY,
    PNAME VARCHAR(100),
    COST DECIMAL(10, 2)
);
CREATE TABLE HUB (
    HID INT PRIMARY KEY,
    LOCATION VARCHAR(255),
    DATE DATE,
    PID INT,
    CID INT,
    FOREIGN KEY (PID) REFERENCES PLAN (PID),
    FOREIGN KEY (CID) REFERENCES CUSTOMER (CID)
);
CREATE TABLE RULE (
    RID INT PRIMARY KEY,
    RNAME VARCHAR(100),
    HID INT,
    FOREIGN KEY (HID) REFERENCES HUB (HID)
);
CREATE TABLE DEVICE (
    DID INT PRIMARY KEY,
    STATUS VARCHAR(30),
    CATEGORY VARCHAR(50),
    DEVNAME VARCHAR(100),
    HID INT,
    FOREIGN KEY (HID) REFERENCES HUB (HID)
);
CREATE TABLE ACTION (
    AID INT PRIMARY KEY,
    ACTIONTYPE VARCHAR(100),
    DID INT,
    FOREIGN KEY (DID) REFERENCES DEVICE (DID)
);
CREATE TABLE `TRIGGER` (
    TID INT PRIMARY KEY,
    `CONDITION` TEXT,
    DID INT,
    FOREIGN KEY (DID) REFERENCES DEVICE (DID)
);
CREATE TABLE EXECUTES (
    AID INT,
    RID INT,
    PRIMARY KEY (AID, RID),
    FOREIGN KEY (AID) REFERENCES ACTION (AID),
    FOREIGN KEY (RID) REFERENCES RULE (RID)
);
CREATE TABLE `IS_ACTIVATED-BY` (
    TID INT,
    RID INT,
    PRIMARY KEY (TID, RID),
    FOREIGN KEY (TID) REFERENCES `TRIGGER` (TID),
    FOREIGN KEY (RID) REFERENCES RULE (RID)
);
CREATE TABLE READING (
    READID INT,
    DID INT,
    READSTATUS VARCHAR(30),
    VALUE VARCHAR(255),
    PRIMARY KEY (READID, DID),
    FOREIGN KEY (DID) REFERENCES DEVICE (DID)
);
CREATE TABLE EVENT (
    EID INT,
    DID INT,
    TIMESTAMP DATETIME(6),
    DESCRIPTION TEXT,
    PRIMARY KEY (EID, DID),
    FOREIGN KEY (DID) REFERENCES DEVICE (DID)
);
CREATE TABLE S_CAMERA (
    SCID INT PRIMARY KEY,
    RESOLUTION VARCHAR(30),
    VIEWFIELD DECIMAL(6, 2),
    FOREIGN KEY (SCID) REFERENCES DEVICE (DID)
);
CREATE TABLE S_LOCK (
    SLID INT PRIMARY KEY,
    LOCKTYPE VARCHAR(50),
    BATTERYLEVEL DECIMAL(5, 2),
    FOREIGN KEY (SLID) REFERENCES DEVICE (DID)
);
CREATE TABLE THERMOSTAT (
    THID INT PRIMARY KEY,
    MINTEMP DECIMAL(6, 2),
    MAXTEMP DECIMAL(6, 2),
    FOREIGN KEY (THID) REFERENCES DEVICE (DID)
);

INSERT INTO CUSTOMER (CID, NAME, ADDRESS, EMAIL)
VALUES (1, 'Ava Mensah', '10 Oak Street', 'ava@example.com'),
(2, 'Ferge Nance', '12 Willow Lane', 'ferge@example.com'),
(3, 'Noah Grant', '34 Park Road', 'noah@example.com'),
(4, 'Zoe Troy', '46 Victory Drive', 'zoe@example.com');


INSERT INTO PLAN (PID, PNAME, COST)
VALUES (1, 'Basic', 9.99),
		(2, 'Plus', 19.99),
		(3, 'Premium', 29.99),
		(4, 'Elite', 39.99);


INSERT INTO HUB (HID, LOCATION, `DATE`, PID, CID)
VALUES	(1, 'Main House', '2026-12-10', 1, 1),
		(2, 'Maya Dance Studio', '2026-10-01', 2, 2),
		(3, 'Ava’s Garage', '2026-10-02', 3, 2),
		(4, 'Noah Home', '2026-10-03', 2, 3);


INSERT INTO `RULE` (RID, RNAME, HID)
VALUES 	(1, 'Lock front door at night', 1),
		(2, 'Secure studio door', 2),
		(3, 'Watch garage entrance', 3),
		(4, 'Evening entry alert', 2);


INSERT INTO DEVICE (DID, STATUS, CATEGORY, DEVNAME, HID)
VALUES
(101, 'online', 'camera', 'Front Door Camera', 1),
(102, 'online', 'lock', 'Front Door Lock', 1),
(103, 'online', 'thermostat', 'Hallway Thermostat', 1),
(104, 'online', 'camera', 'Porch Camera', 2),
(105, 'online', 'lock', 'Side Door Lock', 2),
(106, 'offline', 'thermostat', 'Living Room Thermostat', 2),
(107, 'online', 'camera', 'Studio Camera', 3),
(108, 'online', 'lock', 'Studio Lock', 3),
(109, 'offline', 'thermostat', 'Studio Thermostat', 3);

INSERT INTO `ACTION` (AID, ACTIONTYPE, DID)
VALUES 	(1, 'Lock door', 102),
		(2, 'Lock door', 105),
		(3, 'Start recording', 104),
		(4, 'Send notification', 107);


INSERT INTO `TRIGGER` (TID, `CONDITION`, DID)
VALUES 	(1, 'Time is 10:00 PM', NULL),
		(2, 'Time is 11:00 PM', NULL),
		(3, 'Motion detected', 107),
		(4, 'Motion detected', 104);


INSERT INTO EXECUTES (AID, RID)
VALUES 	(1, 1),
		(1, 2),
		(3, 4),
		(4, 3);


INSERT INTO `IS_ACTIVATED-BY` (TID, RID)
VALUES 	(1, 1),
		(2, 2),
		(3, 3),
		(4, 4);


INSERT INTO READING (READID, DID, READSTATUS, `VALUE`)
VALUES (1, 103, 'normal', '21.5'),
		(1,106, 'normal', '19.1'),
		(2, 106, 'normal', '19.2'),
		(3, 106, 'normal', '19.3');


INSERT INTO `EVENT` (EID, DID, `TIMESTAMP`, DESCRIPTION)
VALUES (1, 102, '2026-12-10 22:00:00', 'Front door locked'),
		(1, 105, '2026-11-11 19:00:00', 'Lock state changed'),
		(2, 105, '2026-10-12 16:00:00', 'Lock state changed'),
		(1, 106, '2026-11-11 17:00:00', 'Temperature logged'),
		(2, 106, '2026-10-12 11:00:00', 'Temperature logged'),
		(3, 106, '2026-11-13 15:00:00', 'Temperature logged');


INSERT INTO S_CAMERA (SCID, RESOLUTION, VIEWFIELD)
VALUES 	(101, '1920x1080', 120.00),
		(104, '2560×1440', 90.00),
		(107, '1920×1080', 120.00);


INSERT INTO S_LOCK (SLID, LOCKTYPE, BATTERYLEVEL)
VALUES 	(102, 'Deadbolt', 85.00),
		(105, 'Deadbolt', 82.00),
		(108, 'Deadbolt', 88.00);



INSERT INTO THERMOSTAT (THID, MINTEMP, MAXTEMP)
VALUES (103, 10.00, 32.00),
		(106, 10.00, 32.00),
        (108, 10.00, 32.00);


