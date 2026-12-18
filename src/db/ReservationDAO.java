package db;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

import model.Reservation;
import model.ReservationNight;
import model.ReservationStatus;

// Gemmer reservationer og finder ledige lejligheder i databasen
public class ReservationDAO {

    // Finder den første lejlighed af typen, som ikke har nogen nat booket i perioden.
    // Perioden går fra ankomstdagen og et antal dage frem (afrejsedagen er ikke med)
    private static final String FIND_AVAILABLE_APARTMENT = """
            SELECT TOP 1 id, number FROM Apartment
            WHERE apartmentTypeId = ?
            AND NOT EXISTS (
                SELECT 1 FROM ReservationNight
                WHERE apartmentId = Apartment.id
                AND nightDate >= ?
                AND nightDate < DATEADD(day, ?, ?)
            )
            ORDER BY id
            """;

    // Finder en bekræftet reservation for lejligheden, hvor datoen er en af nætterne
    private static final String FIND_RESERVATION_ON_DATE = """
            SELECT Reservation.id FROM Reservation
            JOIN ReservationNight ON ReservationNight.reservationId = Reservation.id
            JOIN Apartment ON Apartment.id = Reservation.apartmentId
            WHERE Apartment.number = ? AND ReservationNight.nightDate = ? AND Reservation.status = ?
            """;

    // Gemmer selve reservationen
    private static final String INSERT_RESERVATION = """
            INSERT INTO Reservation (guestId, apartmentId, invoiceDate, status, totalPrice, deposit, individualDiscountPercent)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

    // Gemmer én nat af reservationen
    private static final String INSERT_NIGHT = """
            INSERT INTO ReservationNight (reservationId, apartmentId, nightDate)
            VALUES (?, ?, ?)
            """;

    // Finder en ledig lejlighed og gemmer reservationen med alle nætter i én transaktion
    public void insert(Reservation reservation) throws DataAccessException, ApartmentUnavailableException {
        DBConnection db = DBConnection.getInstance();
        try {
            // Alt herfra gemmes samlet eller slet ikke
            db.startTransaction();
            // Ingen ledig lejlighed: fortryd og giv besked
            if (!findAvailableApartment(db, reservation)) {
                db.rollbackTransaction();
                throw new ApartmentUnavailableException("No apartment of that type is available for the whole stay.");
            }
            // Gem reservationen og få dens nye id tilbage
            try (PreparedStatement ps = db.getConnection().prepareStatement(INSERT_RESERVATION,
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, reservation.getGuestId());
                ps.setInt(2, reservation.getApartmentId());
                ps.setDate(3, Date.valueOf(reservation.getInvoiceDate()));
                // Reservationen gemmes som bekræftet
                ps.setString(4, ReservationStatus.CONFIRMED.name());
                ps.setDouble(5, reservation.getTotalPrice());
                ps.setDouble(6, reservation.getDeposit());
                ps.setDouble(7, reservation.getIndividualDiscountPercent());
                reservation.setId(db.executeInsertWithIdentity(ps));
            }
            // Gem én række for hver nat. Samme PreparedStatement genbruges i løkken
            try (PreparedStatement ps = db.getConnection().prepareStatement(INSERT_NIGHT)) {
                for (ReservationNight night : reservation.getNights()) {
                    ps.setInt(1, reservation.getId());
                    ps.setInt(2, reservation.getApartmentId());
                    ps.setDate(3, Date.valueOf(night.getNightDate()));
                    ps.executeUpdate();
                }
            }
            // Gem det hele for alvor
            db.commitTransaction();
            // Objektet får samme status som i databasen
            reservation.setStatus(ReservationStatus.CONFIRMED);
        } catch (SQLException e) {
            // Noget gik galt: fortryd alt, så der ikke står en halv reservation i databasen
            db.rollbackAfterError();
            // Unik-nøglen på (lejlighed, nat) stopper dobbeltbooking, hvis to når at finde samme lejlighed
            if (DBConnection.isUniqueKeyViolation(e)) {
                throw new ApartmentUnavailableException("Someone else booked the apartment just before you.");
            }
            throw new DataAccessException("Could not save the reservation. Check the guest id.", e);
        }
    }

    // Sand hvis lejligheden har en bekræftet reservation, hvor datoen er en af nætterne.
    // Afrejsedagen er ikke en nat og tæller derfor ikke med
    public boolean hasReservationOn(String apartmentNumber, LocalDate date) throws DataAccessException {
        try (PreparedStatement ps = DBConnection.getInstance().getConnection()
                .prepareStatement(FIND_RESERVATION_ON_DATE)) {
            ps.setString(1, apartmentNumber);
            ps.setDate(2, Date.valueOf(date));
            ps.setString(3, ReservationStatus.CONFIRMED.name());
            return ps.executeQuery().next();
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the reservation.", e);
        }
    }

    // Finder en ledig lejlighed og skriver den på reservationen. Returnerer false, hvis der ikke er nogen
    private boolean findAvailableApartment(DBConnection db, Reservation reservation) throws SQLException {
        try (PreparedStatement ps = db.getConnection().prepareStatement(FIND_AVAILABLE_APARTMENT)) {
            ps.setInt(1, reservation.getApartmentTypeId());
            // Første nat
            ps.setDate(2, Date.valueOf(reservation.getArrivalDate()));
            // Antal nætter lægges til ankomstdagen med DATEADD
            ps.setInt(3, reservation.getNights().size());
            ps.setDate(4, Date.valueOf(reservation.getArrivalDate()));
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                return false;
            }
            reservation.setApartment(rs.getInt("id"), rs.getString("number"));
            return true;
        }
    }
}
