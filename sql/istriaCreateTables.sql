CREATE TABLE Guest (
    id INT IDENTITY(1,1) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    address VARCHAR(200) NULL,
    country VARCHAR(80) NULL,
    phone VARCHAR(30) NULL,
    email VARCHAR(120) NULL
);

CREATE TABLE ApartmentType (
    id INT IDENTITY(1,1) PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    capacity INT NOT NULL CHECK (capacity > 0)
);

CREATE TABLE SeasonPrice (
    id INT IDENTITY(1,1) PRIMARY KEY,
    apartmentTypeId INT NOT NULL REFERENCES ApartmentType(id),
    startDate DATE NOT NULL,
    endDate DATE NOT NULL,
    pricePerNight DECIMAL(10,2) NOT NULL CHECK (pricePerNight >= 0),
    CHECK (endDate >= startDate)
);

CREATE TABLE Apartment (
    id INT IDENTITY(1,1) PRIMARY KEY,
    number VARCHAR(10) NOT NULL UNIQUE,
    apartmentTypeId INT NOT NULL REFERENCES ApartmentType(id)
);

CREATE TABLE Reservation (
    id INT IDENTITY(1,1) PRIMARY KEY,
    guestId INT NOT NULL REFERENCES Guest(id),
    apartmentId INT NOT NULL REFERENCES Apartment(id),
    invoiceDate DATE NOT NULL,
    status VARCHAR(20) NOT NULL,
    totalPrice DECIMAL(10,2) NOT NULL CHECK (totalPrice >= 0),
    deposit DECIMAL(10,2) NOT NULL CHECK (deposit >= 0),
    individualDiscountPercent DECIMAL(5,2) NOT NULL CHECK (individualDiscountPercent BETWEEN 0 AND 100)
);

-- One row per night. The UNIQUE constraint is what actually makes
-- double-booking impossible - enforced by the database, not the GUI.
-- apartmentId is repeated here on purpose: without it the key cannot exist.
CREATE TABLE ReservationNight (
    reservationId INT NOT NULL REFERENCES Reservation(id),
    apartmentId INT NOT NULL REFERENCES Apartment(id),
    nightDate DATE NOT NULL,
    PRIMARY KEY (reservationId, nightDate),
    CONSTRAINT UQ_ApartmentNight UNIQUE (apartmentId, nightDate)
);

CREATE TABLE Facility (
    id INT IDENTITY(1,1) PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    kind VARCHAR(20) NOT NULL CHECK (kind IN ('court', 'fitness'))
);

CREATE TABLE Court (
    id INT IDENTITY(1,1) PRIMARY KEY,
    facilityId INT NOT NULL REFERENCES Facility(id),
    name VARCHAR(50) NOT NULL
);

CREATE TABLE Instructor (
    id INT IDENTITY(1,1) PRIMARY KEY,
    sport VARCHAR(50) NOT NULL,
    pricePerHour DECIMAL(10,2) NOT NULL CHECK (pricePerHour >= 0)
);

-- One row per booking. The facilities are open 8-20, so the last booking starts at 19.
CREATE TABLE ActivityBooking (
    id INT IDENTITY(1,1) PRIMARY KEY,
    apartmentId INT NOT NULL REFERENCES Apartment(id),
    facilityId INT NOT NULL REFERENCES Facility(id),
    courtId INT NULL REFERENCES Court(id),
    instructorId INT NULL REFERENCES Instructor(id),
    date DATE NOT NULL,
    startHour INT NOT NULL CHECK (startHour BETWEEN 8 AND 19)
);

-- Filtered unique indexes. A plain UNIQUE constraint cannot be used: SQL Server
-- allows only one NULL in a unique key, so the second fitness booking in the same
-- hour (courtId NULL) would be rejected. Fitness is limited to 20 by the count in
-- ActivityBookingDAO.insert instead.
CREATE UNIQUE INDEX UQ_CourtSlot ON ActivityBooking (courtId, date, startHour)
    WHERE courtId IS NOT NULL;

CREATE UNIQUE INDEX UQ_InstructorSlot ON ActivityBooking (instructorId, date, startHour)
    WHERE instructorId IS NOT NULL;

-- Design only: created for completeness, not used by the Java code.
CREATE TABLE WaitingListEntry (
    id INT IDENTITY(1,1) PRIMARY KEY,
    facilityId INT NOT NULL REFERENCES Facility(id),
    apartmentId INT NOT NULL REFERENCES Apartment(id),
    date DATE NOT NULL,
    startHour INT NOT NULL,
    requestedAt DATETIME NOT NULL
);
