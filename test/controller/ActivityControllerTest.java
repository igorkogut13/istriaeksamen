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

// Tester reglerne for "Book aktivitet" mod testdatabasen
class ActivityControllerTest {
	// Id'er fra testdataene i sql/istriaInsertData.sql
	private static final int TENNIS = 1;
	private static final int FITNESS = 2;
	private static final int TENNIS_COURT_1 = 1;
	private static final int TENNIS_COURT_2 = 2;
	private static final int BADMINTON_COURT_1 = 7;
	private static final int TENNIS_INSTRUCTOR = 1;
	private static final int BADMINTON_INSTRUCTOR = 2;

	// Om tre dage: inden for bookingvinduet og dagen før-reglen for instruktører
	private LocalDate date = LocalDate.now().plusDays(3);

	private ActivityController controller;

	// Kører før hver test: nulstil databasen og lav reservationer, så lejlighederne må booke
	@BeforeEach
	void setUp() throws Exception {
		TestUtilitiesDB.resetDatabase();
		controller = new ActivityController();
		ReservationController reservationController = new ReservationController();
		// Tre familielejligheder (F1-F3) i 10 nætter fra i dag
		for (int i = 0; i < 3; i++) {
			reservationController.createReservation(1, 1, LocalDate.now(), 10, 0);
		}
		// To singlelejligheder (S1-S2) i 10 nætter fra i dag
		for (int i = 0; i < 2; i++) {
			reservationController.createReservation(2, 2, LocalDate.now(), 10, 0);
		}
	}

	// En gyldig tennisbooking med instruktør bliver gemt
	@Test
	void testBook_tennisWithInstructor_saved() throws Exception {
		ActivityBooking booking = controller.bookActivity("F1", TENNIS, TENNIS_COURT_1, date, 10, TENNIS_INSTRUCTOR);
		assertTrue(booking.getId() > 0);
		assertEquals(1, new ActivityBookingDAO().findForApartmentOnDate("F1", date).size());
	}

	// S3 har ingen reservation og må ikke booke
	@Test
	void testBook_apartmentWithoutReservation_exception() {
		assertRejected("S3", TENNIS, TENNIS_COURT_1, date, 10, null);
	}

	// Før kl. 8, kl. 20 og en ugyldig time bliver afvist
	@Test
	void testBook_closedHours_exception() {
		assertRejected("F1", TENNIS, TENNIS_COURT_1, date, 7, null);
		assertRejected("F1", TENNIS, TENNIS_COURT_1, date, 20, null);
		assertRejected("F1", TENNIS, TENNIS_COURT_1, date, 25, null);
	}

	// Tennis kræver en bane
	@Test
	void testBook_tennisWithoutCourt_exception() {
		assertRejected("F1", TENNIS, null, date, 10, null);
	}

	// En badmintonbane kan ikke bruges til tennis
	@Test
	void testBook_courtOnAnotherFacility_exception() {
		assertRejected("F1", TENNIS, BADMINTON_COURT_1, date, 10, null);
	}

	// En badmintoninstruktør kan ikke bookes til tennis
	@Test
	void testBook_instructorForAnotherSport_exception() {
		assertRejected("F1", TENNIS, TENNIS_COURT_1, date, 10, BADMINTON_INSTRUCTOR);
	}

	// Samme lejlighed kan ikke have to aktiviteter i samme time
	@Test
	void testBook_sameHour_exception() throws Exception {
		controller.bookActivity("F1", TENNIS, TENNIS_COURT_1, date, 10, null);
		assertRejected("F1", FITNESS, null, date, 10, null);
	}

	// Fire bookinger er tilladt, den femte samme dag bliver afvist
	@Test
	void testBook_fifthSameDay_exception() throws Exception {
		for (int hour = 8; hour <= 11; hour++) {
			controller.bookActivity("F1", FITNESS, null, date, hour, null);
		}
		assertRejected("F1", FITNESS, null, date, 12, null);
	}

	// En instruktør kan ikke bookes samme dag
	@Test
	void testBook_instructorSameDay_exception() {
		assertRejected("F1", TENNIS, TENNIS_COURT_1, LocalDate.now(), 19, TENNIS_INSTRUCTOR);
	}

	// Samme instruktør kan ikke være to steder i samme time
	@Test
	void testBook_instructorTwiceSameHour_exception() throws Exception {
		controller.bookActivity("F1", TENNIS, TENNIS_COURT_1, date, 10, TENNIS_INSTRUCTOR);
		assertRejected("F2", TENNIS, TENNIS_COURT_2, date, 10, TENNIS_INSTRUCTOR);
	}

	// To lejligheder kan ikke booke samme bane i samme time
	@Test
	void testBook_sameCourtSlot_exception() throws Exception {
		controller.bookActivity("F1", TENNIS, TENNIS_COURT_1, date, 10, null);
		assertRejected("F2", TENNIS, TENNIS_COURT_1, date, 10, null);
	}

	// Fitness har plads til 20. Person nummer 21 bliver afvist
	@Test
	void testBook_fitnessPerson21_exception() throws Exception {
		ActivityBookingDAO activityBookingDao = new ActivityBookingDAO();
		// 19 bookinger lægges direkte i databasen, fordelt på F1-F3
		for (int i = 0; i < 19; i++) {
			activityBookingDao.insert(new ActivityBooking("F" + (i % 3 + 1), FITNESS, null, date, 9, null), 20);
		}
		// Nummer 20 bliver gemt
		controller.bookActivity("S1", FITNESS, null, date, 9, null);
		// Nummer 21 bliver afvist
		assertRejected("S2", FITNESS, null, date, 9, null);
	}

	// Hjælpemetode: bookingen skal afvises med ActivityUnavailableException
	private void assertRejected(String apartment, int facilityId, Integer courtId, LocalDate day, int hour,
			Integer instructorId) {
		assertThrows(ActivityUnavailableException.class,
				() -> controller.bookActivity(apartment, facilityId, courtId, day, hour, instructorId));
	}
}
