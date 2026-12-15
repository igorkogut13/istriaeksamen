package db;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import model.ActivityBooking;

public class ActivityBookingDAO {

    private static final String FIND_APARTMENT_ID = "SELECT id FROM Apartment WHERE number = ?";

    private static final String FIND_FOR_APARTMENT_ON_DATE = """
            SELECT ActivityBooking.id, ActivityBooking.facilityId, ActivityBooking.courtId,
                ActivityBooking.instructorId, ActivityBooking.startHour
            FROM ActivityBooking
            JOIN Apartment ON Apartment.id = ActivityBooking.apartmentId
            WHERE Apartment.number = ? AND ActivityBooking.date = ?
            """;

    private static final String COUNT_BOOKED_FOR_COURT_SLOT = """
            SELECT COUNT(*) AS n FROM ActivityBooking
            WHERE facilityId = ? AND courtId = ? AND date = ? AND startHour = ?
            """;

    private static final String COUNT_BOOKED_FOR_FITNESS_SLOT = """
            SELECT COUNT(*) AS n FROM ActivityBooking
            WHERE facilityId = ? AND courtId IS NULL AND date = ? AND startHour = ?
            """;

    private static final String FIND_INSTRUCTOR_SLOT = """
            SELECT id FROM ActivityBooking
            WHERE instructorId = ? AND date = ? AND startHour = ?
            """;

    private static final String LOCK_FACILITY = "SELECT id FROM Facility WITH (UPDLOCK) WHERE id = ?";

    private static final String INSERT_BOOKING = """
            INSERT INTO ActivityBooking (apartmentId, facilityId, courtId, instructorId, date, startHour)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

    public List<ActivityBooking> findForApartmentOnDate(String apartmentNumber, LocalDate date)
            throws DataAccessException {
        List<ActivityBooking> bookings = new ArrayList<>();
        try (PreparedStatement ps = DBConnection.getInstance().getConnection()
                .prepareStatement(FIND_FOR_APARTMENT_ON_DATE)) {
            ps.setString(1, apartmentNumber);
            ps.setDate(2, Date.valueOf(date));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Integer courtId = (Integer) rs.getObject("courtId");
                Integer instructorId = (Integer) rs.getObject("instructorId");
                ActivityBooking booking = new ActivityBooking(apartmentNumber, rs.getInt("facilityId"), courtId, date,
                        rs.getInt("startHour"), instructorId);
                booking.setId(rs.getInt("id"));
                bookings.add(booking);
            }
            return bookings;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the bookings.", e);
        }
    }

    public int countBookedForSlot(int facilityId, Integer courtId, LocalDate date, int startHour)
            throws DataAccessException {
        try {
            return countSlot(facilityId, courtId, date, startHour);
        } catch (SQLException e) {
            throw new DataAccessException("Could not count the bookings.", e);
        }
    }

    private int countSlot(int facilityId, Integer courtId, LocalDate date, int startHour)
            throws SQLException, DataAccessException {
        String sql = (courtId != null) ? COUNT_BOOKED_FOR_COURT_SLOT : COUNT_BOOKED_FOR_FITNESS_SLOT;
        try (PreparedStatement ps = DBConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            if (courtId != null) {
                ps.setInt(2, courtId);
                ps.setDate(3, Date.valueOf(date));
                ps.setInt(4, startHour);
            } else {
                ps.setDate(2, Date.valueOf(date));
                ps.setInt(3, startHour);
            }
            ResultSet rs = ps.executeQuery();
            rs.next();
            return rs.getInt("n");
        }
    }

    public boolean isInstructorBooked(int instructorId, LocalDate date, int startHour) throws DataAccessException {
        try (PreparedStatement ps = DBConnection.getInstance().getConnection().prepareStatement(FIND_INSTRUCTOR_SLOT)) {
            ps.setInt(1, instructorId);
            ps.setDate(2, Date.valueOf(date));
            ps.setInt(3, startHour);
            return ps.executeQuery().next();
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the instructor.", e);
        }
    }

    public void insert(ActivityBooking booking, int capacity)
            throws DataAccessException, ActivityUnavailableException {
        DBConnection db = DBConnection.getInstance();
        int apartmentId = findApartmentId(db, booking.getApartmentNumber());
        try {
            db.startTransaction();
            lockFacility(db, booking.getFacilityId());
            int booked = countSlot(booking.getFacilityId(), booking.getCourtId(), booking.getDate(),
                    booking.getStartHour());
            if (booked >= capacity) {
                db.rollbackTransaction();
                throw new ActivityUnavailableException("Someone else took the last place just before you.");
            }
            insertBooking(db, booking, apartmentId);
            db.commitTransaction();
        } catch (SQLException e) {
            db.rollbackAfterError();
            if (DBConnection.isUniqueKeyViolation(e)) {
                throw new ActivityUnavailableException("Someone else booked the court or the instructor just before you.");
            }
            throw new DataAccessException("Could not save the booking.", e);
        }
    }

    private void lockFacility(DBConnection db, int facilityId) throws SQLException {
        try (PreparedStatement ps = db.getConnection().prepareStatement(LOCK_FACILITY)) {
            ps.setInt(1, facilityId);
            ps.executeQuery().next();
        }
    }

    private void insertBooking(DBConnection db, ActivityBooking booking, int apartmentId) throws SQLException {
        try (PreparedStatement ps = db.getConnection().prepareStatement(INSERT_BOOKING,
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, apartmentId);
            ps.setInt(2, booking.getFacilityId());
            if (booking.getCourtId() == null) {
                ps.setNull(3, java.sql.Types.INTEGER);
            } else {
                ps.setInt(3, booking.getCourtId());
            }
            if (booking.getInstructorId() == null) {
                ps.setNull(4, java.sql.Types.INTEGER);
            } else {
                ps.setInt(4, booking.getInstructorId());
            }
            ps.setDate(5, Date.valueOf(booking.getDate()));
            ps.setInt(6, booking.getStartHour());
            booking.setId(db.executeInsertWithIdentity(ps));
        }
    }

    private int findApartmentId(DBConnection db, String apartmentNumber) throws DataAccessException {
        try (PreparedStatement ps = db.getConnection().prepareStatement(FIND_APARTMENT_ID)) {
            ps.setString(1, apartmentNumber);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                throw new DataAccessException("Unknown apartment number.", null);
            }
            return rs.getInt("id");
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the apartment.", e);
        }
    }
}
