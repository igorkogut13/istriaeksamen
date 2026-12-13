-- Udnyttelse pr. facilitet og dag: bookede pladser i forhold til aabne pladser.
-- Koeres af ledelsen i SSMS. En bane har 1 plads pr. time, fitness har 20.
-- Faciliteterne har aabent 12 timer om dagen (8-20). Dage uden bookinger vises ikke.

SELECT f.name AS facility,
       b.date,
       COUNT(*) AS bookedPlaces,
       p.places * 12 AS openPlaces,
       CAST(100.0 * COUNT(*) / (p.places * 12) AS DECIMAL(5,1)) AS percentUsed
FROM ActivityBooking b
JOIN Facility f ON f.id = b.facilityId
JOIN (
    SELECT f2.id,
           CASE WHEN f2.kind = 'fitness' THEN 20 ELSE COUNT(c.id) END AS places
    FROM Facility f2
    LEFT JOIN Court c ON c.facilityId = f2.id
    GROUP BY f2.id, f2.kind
) p ON p.id = f.id
GROUP BY f.name, b.date, p.places
ORDER BY b.date, f.name;
