package controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import db.ActivityBookingDAO;
import db.ActivityUnavailableException;
import db.TestUtilitiesDB;
import model.ActivityBooking;

class ActivityControllerTest {
	private static final int TENNIS = 1;
	private static final int FITNESS = 2;
	private static final int TENNIS_COURT_1 = 1;
	private static final int TENNIS_COURT_2 = 2;
	private static final int BADMINTON_COURT_1 = 7;
	private static final int TENNIS_INSTRUCTOR = 1;
	private static final int BADMINTON_INSTRUCTOR = 2;

	private LocalDate date = LocalDate.now().plusDays(3);

	private ActivityController controller;

	@BeforeEach
	void setUp() throws Exception {
		TestUtilitiesDB.resetDatabase();
		controller = new ActivityController();
		ReservationController reservationController = new ReservationController();
		for (int i = 0; i < 3; i++) {
			reservationController.createReservation(1, 1, LocalDate.now(), 10, 0);
		}
		for (int i = 0; i < 2; i++) {
			reservationController.createReservation(2, 2, LocalDate.now(), 10, 0);
		}
	}

	@Test
	void testBook_tennisWithInstructor_saved() throws Exception {
		ActivityBooking booking = controller.bookActivity("F1", TENNIS, TENNIS_COURT_1, date, 10, TENNIS_INSTRUCTOR);
		assertTrue(booking.getId() > 0);
		assertEquals(1, new ActivityBookingDAO().findForApartmentOnDate("F1", date).size());
	}

	@Test
	void testBook_apartmentWithoutReservation_exception() {
		assertRejected("S3", TENNIS, TENNIS_COURT_1, date, 10, null);
	}

	@Test
	void testBook_closedHours_exception() {
		assertRejected("F1", TENNIS, TENNIS_COURT_1, date, 7, null);
		assertRejected("F1", TENNIS, TENNIS_COURT_1, date, 20, null);
		assertRejected("F1", TENNIS, TENNIS_COURT_1, date, 25, null);
	}

	@Test
	void testBook_tennisWithoutCourt_exception() {
		assertRejected("F1", TENNIS, null, date, 10, null);
	}

	@Test
	void testBook_courtOnAnotherFacility_exception() {
		assertRejected("F1", TENNIS, BADMINTON_COURT_1, date, 10, null);
	}

	@Test
	void testBook_instructorForAnotherSport_exception() {
		assertRejected("F1", TENNIS, TENNIS_COURT_1, date, 10, BADMINTON_INSTRUCTOR);
	}

	@Test
	void testBook_sameHour_exception() throws Exception {
		controller.bookActivity("F1", TENNIS, TENNIS_COURT_1, date, 10, null);
		assertRejected("F1", FITNESS, null, date, 10, null);
	}

	@Test
	void testBook_fifthSameDay_exception() throws Exception {
		for (int hour = 8; hour <= 11; hour++) {
			controller.bookActivity("F1", FITNESS, null, date, hour, null);
		}
		assertRejected("F1", FITNESS, null, date, 12, null);
	}

	@Test
	void testBook_instructorSameDay_exception() {
		assertRejected("F1", TENNIS, TENNIS_COURT_1, LocalDate.now(), 19, TENNIS_INSTRUCTOR);
	}

	@Test
	void testBook_instructorTwiceSameHour_exception() throws Exception {
		controller.bookActivity("F1", TENNIS, TENNIS_COURT_1, date, 10, TENNIS_INSTRUCTOR);
		assertRejected("F2", TENNIS, TENNIS_COURT_2, date, 10, TENNIS_INSTRUCTOR);
	}

	@Test
	void testBook_sameCourtSlot_exception() throws Exception {
		controller.bookActivity("F1", TENNIS, TENNIS_COURT_1, date, 10, null);
		assertRejected("F2", TENNIS, TENNIS_COURT_1, date, 10, null);
	}

	@Test
	void testBook_fitnessPerson21_exception() throws Exception {
		ActivityBookingDAO activityBookingDao = new ActivityBookingDAO();
		for (int i = 0; i < 19; i++) {
			activityBookingDao.insert(new ActivityBooking("F" + (i % 3 + 1), FITNESS, null, date, 9, null), 20);
		}
		controller.bookActivity("S1", FITNESS, null, date, 9, null);
		assertRejected("S2", FITNESS, null, date, 9, null);
	}

	private void assertRejected(String apartment, int facilityId, Integer courtId, LocalDate day, int hour,
			Integer instructorId) {
		assertThrows(ActivityUnavailableException.class,
				() -> controller.bookActivity(apartment, facilityId, courtId, day, hour, instructorId));
	}
}
