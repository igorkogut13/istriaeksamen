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

// Læser og gemmer aktivitetsbookinger i databasen.
// Alle SQL-sætninger bruger PreparedStatement med ?, så brugerens input aldrig sættes direkte ind i SQL'en
// (det beskytter mod SQL injection).
public class ActivityBookingDAO {

    // Finder lejlighedens id ud fra dens nummer
    private static final String FIND_APARTMENT_ID = "SELECT id FROM Apartment WHERE number = ?";

    // Finder alle bookinger for en lejlighed på en bestemt dag
    private static final String FIND_FOR_APARTMENT_ON_DATE = """
            SELECT ActivityBooking.id, ActivityBooking.facilityId, ActivityBooking.courtId,
                ActivityBooking.instructorId, ActivityBooking.startHour
            FROM ActivityBooking
            JOIN Apartment ON Apartment.id = ActivityBooking.apartmentId
            WHERE Apartment.number = ? AND ActivityBooking.date = ?
            """;

    // Tæller bookinger på én bane i én time (faciliteter med baner)
    private static final String COUNT_BOOKED_FOR_COURT_SLOT = """
            SELECT COUNT(*) AS n FROM ActivityBooking
            WHERE facilityId = ? AND courtId = ? AND date = ? AND startHour = ?
            """;

    // Tæller bookinger i fitness i én time (fitness har ingen baner, så courtId er NULL)
    private static final String COUNT_BOOKED_FOR_FITNESS_SLOT = """
            SELECT COUNT(*) AS n FROM ActivityBooking
            WHERE facilityId = ? AND courtId IS NULL AND date = ? AND startHour = ?
            """;

    // Finder ud af, om instruktøren allerede er booket i den time
    private static final String FIND_INSTRUCTOR_SLOT = """
            SELECT id FROM ActivityBooking
            WHERE instructorId = ? AND date = ? AND startHour = ?
            """;

    // Låser faciliteten med UPDLOCK, så to bookinger på samme facilitet ikke kan tælle og gemme på samme tid
    private static final String LOCK_FACILITY = "SELECT id FROM Facility WITH (UPDLOCK) WHERE id = ?";

    // Gemmer en ny booking
    private static final String INSERT_BOOKING = """
            INSERT INTO ActivityBooking (apartmentId, facilityId, courtId, instructorId, date, startHour)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

    // Henter lejlighedens bookinger på en dag. Bruges til reglerne om samme time og højst fire om dagen
    public List<ActivityBooking> findForApartmentOnDate(String apartmentNumber, LocalDate date)
            throws DataAccessException {
        List<ActivityBooking> bookings = new ArrayList<>();
        // try-with-resources lukker PreparedStatement automatisk bagefter
        try (PreparedStatement ps = DBConnection.getInstance().getConnection()
                .prepareStatement(FIND_FOR_APARTMENT_ON_DATE)) {
            // Sæt værdierne ind på ?-pladserne
            ps.setString(1, apartmentNumber);
            ps.setDate(2, Date.valueOf(date));
            ResultSet rs = ps.executeQuery();
            // Lav et objekt for hver række i resultatet
            while (rs.next()) {
                // getObject bruges, fordi kolonnen kan være NULL. getInt ville give 0 i stedet for null
                Integer courtId = (Integer) rs.getObject("courtId");
                Integer instructorId = (Integer) rs.getObject("instructorId");
                ActivityBooking booking = new ActivityBooking(apartmentNumber, rs.getInt("facilityId"), courtId, date,
                        rs.getInt("startHour"), instructorId);
                booking.setId(rs.getInt("id"));
                bookings.add(booking);
            }
            return bookings;
        } catch (SQLException e) {
            // Databasefejl pakkes ind i vores egen exception, så de lag ovenover ikke skal kende til SQL
            throw new DataAccessException("Could not read the bookings.", e);
        }
    }

    // Tæller hvor mange der er booket på en bane eller i fitness i en bestemt time
    public int countBookedForSlot(int facilityId, Integer courtId, LocalDate date, int startHour)
            throws DataAccessException {
        try {
            return countSlot(facilityId, courtId, date, startHour);
        } catch (SQLException e) {
            throw new DataAccessException("Could not count the bookings.", e);
        }
    }

    // Selve optællingen. Bruges både før og inde i transaktionen i insert
    private int countSlot(int facilityId, Integer courtId, LocalDate date, int startHour)
            throws SQLException, DataAccessException {
        // Med bane tælles på banen, uden bane (fitness) tælles på hele faciliteten
        String sql = (courtId != null) ? COUNT_BOOKED_FOR_COURT_SLOT : COUNT_BOOKED_FOR_FITNESS_SLOT;
        try (PreparedStatement ps = DBConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            if (courtId != null) {
                // Banesætningen har fire ?-pladser
                ps.setInt(2, courtId);
                ps.setDate(3, Date.valueOf(date));
                ps.setInt(4, startHour);
            } else {
                // Fitnesssætningen har kun tre ?-pladser
                ps.setDate(2, Date.valueOf(date));
                ps.setInt(3, startHour);
            }
            ResultSet rs = ps.executeQuery();
            // COUNT(*) giver altid præcis én række
            rs.next();
            return rs.getInt("n");
        }
    }

    // Sand hvis instruktøren allerede har en booking i den time
    public boolean isInstructorBooked(int instructorId, LocalDate date, int startHour) throws DataAccessException {
        try (PreparedStatement ps = DBConnection.getInstance().getConnection().prepareStatement(FIND_INSTRUCTOR_SLOT)) {
            ps.setInt(1, instructorId);
            ps.setDate(2, Date.valueOf(date));
            ps.setInt(3, startHour);
            // Findes der en række, er instruktøren optaget
            return ps.executeQuery().next();
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the instructor.", e);
        }
    }

    // Gemmer en booking i en transaktion. Enten bliver alt gemt, eller også bliver intet gemt
    public void insert(ActivityBooking booking, int capacity)
            throws DataAccessException, ActivityUnavailableException {
        DBConnection db = DBConnection.getInstance();
        // Lejlighedens id findes før transaktionen starter
        int apartmentId = findApartmentId(db, booking.getApartmentNumber());
        try {
            // Slå autocommit fra, så de næste sætninger hører til samme transaktion
            db.startTransaction();
            // Lås faciliteten, så andre må vente, til vi er færdige
            lockFacility(db, booking.getFacilityId());
            // Tæl igen inde i låsen. Nogen kan have booket, siden controlleren talte
            int booked = countSlot(booking.getFacilityId(), booking.getCourtId(), booking.getDate(),
                    booking.getStartHour());
            // Er der fuldt, rulles transaktionen tilbage, og gæsten får besked
            if (booked >= capacity) {
                db.rollbackTransaction();
                throw new ActivityUnavailableException("Someone else took the last place just before you.");
            }
            insertBooking(db, booking, apartmentId);
            // Gem bookingen for alvor. Låsen slippes her
            db.commitTransaction();
        } catch (SQLException e) {
            // Gik noget galt, rulles alt tilbage, så der ikke står en halv booking i databasen
            db.rollbackAfterError();
            // Unik-nøglen i databasen stopper to bookinger af samme bane eller instruktør i samme time
            if (DBConnection.isUniqueKeyViolation(e)) {
                throw new ActivityUnavailableException("Someone else booked the court or the instructor just before you.");
            }
            throw new DataAccessException("Could not save the booking.", e);
        }
    }

    // Låser facilitetens række i databasen, indtil transaktionen er færdig
    private void lockFacility(DBConnection db, int facilityId) throws SQLException {
        try (PreparedStatement ps = db.getConnection().prepareStatement(LOCK_FACILITY)) {
            ps.setInt(1, facilityId);
            // Låsen tages, når rækken læses
            ps.executeQuery().next();
        }
    }

    // Indsætter bookingen og giver objektet det id, databasen har lavet
    private void insertBooking(DBConnection db, ActivityBooking booking, int apartmentId) throws SQLException {
        // RETURN_GENERATED_KEYS gør, at vi kan få det nye id tilbage
        try (PreparedStatement ps = db.getConnection().prepareStatement(INSERT_BOOKING,
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, apartmentId);
            ps.setInt(2, booking.getFacilityId());
            // Fitness har ingen bane, så kolonnen sættes til NULL
            if (booking.getCourtId() == null) {
                ps.setNull(3, java.sql.Types.INTEGER);
            } else {
                ps.setInt(3, booking.getCourtId());
            }
            // Uden instruktør sættes kolonnen til NULL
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

    // Finder lejlighedens id ud fra nummeret, fx "F1"
    private int findApartmentId(DBConnection db, String apartmentNumber) throws DataAccessException {
        try (PreparedStatement ps = db.getConnection().prepareStatement(FIND_APARTMENT_ID)) {
            ps.setString(1, apartmentNumber);
            ResultSet rs = ps.executeQuery();
            // Ingen række betyder, at lejligheden ikke findes
            if (!rs.next()) {
                throw new DataAccessException("Unknown apartment number.", null);
            }
            return rs.getInt("id");
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the apartment.", e);
        }
    }
}
