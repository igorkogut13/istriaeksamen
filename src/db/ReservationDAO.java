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

public class ReservationDAO {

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

    private static final String FIND_RESERVATION_ON_DATE = """
            SELECT Reservation.id FROM Reservation
            JOIN ReservationNight ON ReservationNight.reservationId = Reservation.id
            JOIN Apartment ON Apartment.id = Reservation.apartmentId
            WHERE Apartment.number = ? AND ReservationNight.nightDate = ? AND Reservation.status = ?
            """;

    private static final String INSERT_RESERVATION = """
            INSERT INTO Reservation (guestId, apartmentId, invoiceDate, status, totalPrice, deposit, individualDiscountPercent)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String INSERT_NIGHT = """
            INSERT INTO ReservationNight (reservationId, apartmentId, nightDate)
            VALUES (?, ?, ?)
            """;

    public void insert(Reservation reservation) throws DataAccessException, ApartmentUnavailableException {
        DBConnection db = DBConnection.getInstance();
        try {
            db.startTransaction();
            if (!findAvailableApartment(db, reservation)) {
                db.rollbackTransaction();
                throw new ApartmentUnavailableException("No apartment of that type is available for the whole stay.");
            }
            try (PreparedStatement ps = db.getConnection().prepareStatement(INSERT_RESERVATION,
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, reservation.getGuestId());
                ps.setInt(2, reservation.getApartmentId());
                ps.setDate(3, Date.valueOf(reservation.getInvoiceDate()));
                ps.setString(4, ReservationStatus.CONFIRMED.name());
                ps.setDouble(5, reservation.getTotalPrice());
                ps.setDouble(6, reservation.getDeposit());
                ps.setDouble(7, reservation.getIndividualDiscountPercent());
                reservation.setId(db.executeInsertWithIdentity(ps));
            }
            try (PreparedStatement ps = db.getConnection().prepareStatement(INSERT_NIGHT)) {
                for (ReservationNight night : reservation.getNights()) {
                    ps.setInt(1, reservation.getId());
                    ps.setInt(2, reservation.getApartmentId());
                    ps.setDate(3, Date.valueOf(night.getNightDate()));
                    ps.executeUpdate();
                }
            }
            db.commitTransaction();
            reservation.setStatus(ReservationStatus.CONFIRMED);
        } catch (SQLException e) {
            db.rollbackAfterError();
            if (DBConnection.isUniqueKeyViolation(e)) {
                throw new ApartmentUnavailableException("Someone else booked the apartment just before you.");
            }
            throw new DataAccessException("Could not save the reservation. Check the guest id.", e);
        }
    }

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

    private boolean findAvailableApartment(DBConnection db, Reservation reservation) throws SQLException {
        try (PreparedStatement ps = db.getConnection().prepareStatement(FIND_AVAILABLE_APARTMENT)) {
            ps.setInt(1, reservation.getApartmentTypeId());
            ps.setDate(2, Date.valueOf(reservation.getArrivalDate()));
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
