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

public class ActivityController {
    private static final int COURT_CAPACITY = 1;
    private static final int FITNESS_CAPACITY = 20;
    private static final int MAX_BOOKINGS_PER_APARTMENT_PER_DAY = 4;

    private ReservationDAO reservationDao;
    private FacilityDAO facilityDao;
    private ActivityBookingDAO activityBookingDao;

    public ActivityController() {
        reservationDao = new ReservationDAO();
        facilityDao = new FacilityDAO();
        activityBookingDao = new ActivityBookingDAO();
    }

    public ActivityBooking bookActivity(String apartmentNumber, int facilityId, Integer courtId, LocalDate date,
            int startHour, Integer instructorId) throws DataAccessException, ActivityUnavailableException {
        synchronized (DBConnection.class) {
            checkPreconditions(apartmentNumber, facilityId, courtId, date, instructorId);
            List<ActivityBooking> existingBookings = activityBookingDao.findForApartmentOnDate(apartmentNumber, date);
            ActivityBooking booking = new ActivityBooking(apartmentNumber, facilityId, courtId, date, startHour,
                    instructorId);
            checkRules(booking, existingBookings);
            int capacity = (courtId != null) ? COURT_CAPACITY : FITNESS_CAPACITY;
            if (activityBookingDao.countBookedForSlot(facilityId, courtId, date, startHour) >= capacity) {
                throw new ActivityUnavailableException("The facility is fully booked at that time.");
            }
            activityBookingDao.insert(booking, capacity);
            return booking;
        }
    }

    private void checkPreconditions(String apartmentNumber, int facilityId, Integer courtId, LocalDate date,
            Integer instructorId) throws DataAccessException, ActivityUnavailableException {
        if (!reservationDao.hasReservationOn(apartmentNumber, date)) {
            throw new ActivityUnavailableException("The apartment has no confirmed reservation on that date.");
        }
        String kind = facilityDao.findKind(facilityId);
        if (kind == null) {
            throw new ActivityUnavailableException("The facility does not exist.");
        }
        if (kind.equals("court") && courtId == null) {
            throw new ActivityUnavailableException("Choose a court for this facility.");
        }
        if (courtId != null && !facilityDao.hasCourt(facilityId, courtId)) {
            throw new ActivityUnavailableException("The court does not belong to this facility.");
        }
        if (instructorId != null && !facilityDao.hasInstructor(facilityId, instructorId)) {
            throw new ActivityUnavailableException("The instructor does not teach at this facility.");
        }
    }

    private void checkRules(ActivityBooking booking, List<ActivityBooking> existingBookings)
            throws DataAccessException, ActivityUnavailableException {
        LocalDateTime now = LocalDateTime.now();
        if (!booking.isWithinOpeningHours()) {
            throw new ActivityUnavailableException("The facilities are open from 8 to 20.");
        }
        if (booking.overlapsAnyOf(existingBookings)) {
            throw new ActivityUnavailableException("The apartment already has a booking at that time.");
        }
        if (existingBookings.size() >= MAX_BOOKINGS_PER_APARTMENT_PER_DAY) {
            throw new ActivityUnavailableException("The apartment already has 4 activities that day.");
        }
        if (!booking.isWithinBookingWindow(now)) {
            throw new ActivityUnavailableException("Book at most 7 days ahead and at least 1 hour before.");
        }
        if (!booking.isInstructorBookedInTime(now)) {
            throw new ActivityUnavailableException("An instructor must be booked the day before at the latest.");
        }
        if (booking.getInstructorId() != null && activityBookingDao.isInstructorBooked(booking.getInstructorId(),
                booking.getDate(), booking.getStartHour())) {
            throw new ActivityUnavailableException("The instructor is already booked at that time.");
        }
    }
}
