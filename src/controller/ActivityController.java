package controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import db.ActivityBookingDAO;
import db.ActivityUnavailableException;
import db.DBConnection;
import db.DataAccessException;
import db.FacilityDAO;
import db.ReservationDAO;
import model.ActivityBooking;

// Styrer use casen "Book aktivitet". Tjekker alle regler, før bookingen gemmes
public class ActivityController {
    // Én gæst ad gangen på en bane
    private static final int COURT_CAPACITY = 1;
    // Højst 20 personer i fitness i samme time
    private static final int FITNESS_CAPACITY = 20;
    // Højst fire aktiviteter pr. lejlighed pr. dag (tælles pr. lejlighed, ikke pr. gæst)
    private static final int MAX_BOOKINGS_PER_APARTMENT_PER_DAY = 4;

    private ReservationDAO reservationDao;
    private FacilityDAO facilityDao;
    private ActivityBookingDAO activityBookingDao;

    public ActivityController() {
        reservationDao = new ReservationDAO();
        facilityDao = new FacilityDAO();
        activityBookingDao = new ActivityBookingDAO();
    }

    // Booker en aktivitet. Kaster ActivityUnavailableException med en forklaring, hvis det ikke kan lade sig gøre
    public ActivityBooking bookActivity(String apartmentNumber, int facilityId, Integer courtId, LocalDate date,
            int startHour, Integer instructorId) throws DataAccessException, ActivityUnavailableException {
        // Kun én tråd ad gangen bruger den fælles databaseforbindelse
        synchronized (DBConnection.class) {
            // Findes lejligheden, faciliteten, banen og instruktøren, og passer de sammen?
            checkPreconditions(apartmentNumber, facilityId, courtId, date, instructorId);
            // Lejlighedens bookinger samme dag, til reglerne om samme time og højst fire
            List<ActivityBooking> existingBookings = activityBookingDao.findForApartmentOnDate(apartmentNumber, date);
            ActivityBooking booking = new ActivityBooking(apartmentNumber, facilityId, courtId, date, startHour,
                    instructorId);
            // Åbningstid, overlap, antal, bookingvindue og instruktør
            checkRules(booking, existingBookings);
            // Bane eller fitness bestemmer, hvor mange der må være
            int capacity = (courtId != null) ? COURT_CAPACITY : FITNESS_CAPACITY;
            // Første tjek af pladser. DAO'en tæller igen inde i transaktionen
            if (activityBookingDao.countBookedForSlot(facilityId, courtId, date, startHour) >= capacity) {
                throw new ActivityUnavailableException("The facility is fully booked at that time.");
            }
            activityBookingDao.insert(booking, capacity);
            return booking;
        }
    }

    // Tjekker at oplysningerne findes og passer sammen
    private void checkPreconditions(String apartmentNumber, int facilityId, Integer courtId, LocalDate date,
            Integer instructorId) throws DataAccessException, ActivityUnavailableException {
        // Kun gæster med en bekræftet reservation den dag må booke
        if (!reservationDao.hasReservationOn(apartmentNumber, date)) {
            throw new ActivityUnavailableException("The apartment has no confirmed reservation on that date.");
        }
        String kind = facilityDao.findKind(facilityId);
        // Faciliteten skal findes
        if (kind == null) {
            throw new ActivityUnavailableException("The facility does not exist.");
        }
        // En facilitet med baner kræver, at der er valgt en bane
        if (kind.equals("court") && courtId == null) {
            throw new ActivityUnavailableException("Choose a court for this facility.");
        }
        // Banen skal høre til den valgte facilitet
        if (courtId != null && !facilityDao.hasCourt(facilityId, courtId)) {
            throw new ActivityUnavailableException("The court does not belong to this facility.");
        }
        // Instruktøren skal undervise i den valgte sport
        if (instructorId != null && !facilityDao.hasInstructor(facilityId, instructorId)) {
            throw new ActivityUnavailableException("The instructor does not teach at this facility.");
        }
    }

    // Tjekker forretningsreglerne for bookingen
    private void checkRules(ActivityBooking booking, List<ActivityBooking> existingBookings)
            throws DataAccessException, ActivityUnavailableException {
        // Tidspunktet hentes én gang, så alle regler bruger samme "nu"
        LocalDateTime now = LocalDateTime.now();
        if (!booking.isWithinOpeningHours()) {
            throw new ActivityUnavailableException("The facilities are open from 8 to 20.");
        }
        // Lejligheden må ikke have to aktiviteter i samme time
        if (booking.overlapsAnyOf(existingBookings)) {
            throw new ActivityUnavailableException("The apartment already has a booking at that time.");
        }
        // Der må højst være fire bookinger om dagen
        if (existingBookings.size() >= MAX_BOOKINGS_PER_APARTMENT_PER_DAY) {
            throw new ActivityUnavailableException("The apartment already has 4 activities that day.");
        }
        // Højst 7 dage frem og mindst 1 time før
        if (!booking.isWithinBookingWindow(now)) {
            throw new ActivityUnavailableException("Book at most 7 days ahead and at least 1 hour before.");
        }
        // En instruktør skal bookes senest dagen før
        if (!booking.isInstructorBookedInTime(now)) {
            throw new ActivityUnavailableException("An instructor must be booked the day before at the latest.");
        }
        // Instruktøren må ikke være booket i samme time et andet sted
        if (booking.getInstructorId() != null && activityBookingDao.isInstructorBooked(booking.getInstructorId(),
                booking.getDate(), booking.getStartHour())) {
            throw new ActivityUnavailableException("The instructor is already booked at that time.");
        }
    }
}
