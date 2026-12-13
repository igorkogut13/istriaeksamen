INSERT INTO Guest (name, address, country, phone, email) VALUES
    ('Anna Novak', 'Test Street 1', 'Croatia', '00000001', 'anna@example.com'),
    ('Marco Rossi', 'Test Street 2', 'Italy', '00000002', 'marco@example.com');

-- Family room: 5 people, 145 EUR per night. Single room: 90 EUR per night (the case).
-- The case gives no capacity for the single room. 1 is an assumption.
INSERT INTO ApartmentType (name, capacity) VALUES ('Family', 5), ('Single', 1);

-- One broad season: the case gives no season dates or season prices.
INSERT INTO SeasonPrice (apartmentTypeId, startDate, endDate, pricePerNight)
VALUES
    (1, '2026-01-01', '2028-12-31', 145),
    (2, '2026-01-01', '2028-12-31', 90);

-- Six demo apartments. The resort has 104.
INSERT INTO Apartment (number, apartmentTypeId) VALUES
    ('F1', 1), ('F2', 1), ('F3', 1),
    ('S1', 2), ('S2', 2), ('S3', 2);

-- The facilities that must be booked, with the number of courts from the case.
INSERT INTO Facility (name, kind) VALUES
    ('Tennis', 'court'), ('Fitness', 'fitness'), ('Badminton', 'court'),
    ('Volleyball', 'court'), ('Handball', 'court');

INSERT INTO Court (facilityId, name) VALUES
    (1, 'Tennis 1'), (1, 'Tennis 2'), (1, 'Tennis 3'), (1, 'Tennis 4'), (1, 'Tennis 5'), (1, 'Tennis 6'),
    (3, 'Badminton 1'), (3, 'Badminton 2'), (3, 'Badminton 3'), (3, 'Badminton 4'),
    (4, 'Volleyball 1'), (4, 'Volleyball 2'),
    (5, 'Handball 1'), (5, 'Handball 2');

INSERT INTO Instructor (sport, pricePerHour) VALUES
    ('Tennis', 40), ('Badminton', 40), ('Golf', 50), ('Swimming', 60);
