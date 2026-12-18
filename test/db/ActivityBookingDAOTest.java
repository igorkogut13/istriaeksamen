package db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import model.ActivityBooking;

// Tester at aktivitetsbookinger gemmes, tælles og afvises korrekt i databasen
class ActivityBookingDAOTest {
	// Id'er fra testdataene
	private static final int TENNIS = 1;
	private static final int COURT_1 = 1;
	private static final int COURT_2 = 2;
	private static final int FITNESS = 2;
	private static final int TENNIS_INSTRUCTOR = 1;
	private LocalDate date = LocalDate.of(2027, 6, 10);

	private ActivityBookingDAO activityBookingDao;

	// Kører før hver test: start med en ren database
	@BeforeEach
	void setUp() throws Exception {
		TestUtilitiesDB.resetDatabase();
		activityBookingDao = new ActivityBookingDAO();
	}

	// En gemt booking får et id og kan findes igen
	@Test
	void testInsert_sameApartmentAndDate_found() throws Exception {
		ActivityBooking booking = new ActivityBooking("F1", TENNIS, COURT_1, date, 10, null);
		activityBookingDao.insert(booking, 1);
		assertTrue(booking.getId() > 0);
		assertEquals(1, activityBookingDao.findForApartmentOnDate("F1", date).size());
	}

	// Optællingen tæller kun den rigtige bane og time
	@Test
	void testCount_sameCourtAndHour_one() throws Exception {
		activityBookingDao.insert(new ActivityBooking("F1", TENNIS, COURT_1, date, 10, null), 1);
		assertEquals(1, activityBookingDao.countBookedForSlot(TENNIS, COURT_1, date, 10));
		assertEquals(0, activityBookingDao.countBookedForSlot(TENNIS, COURT_1, date, 11));
	}

	// Fitness uden bane tælles på hele faciliteten
	@Test
	void testCount_fitnessWithoutCourt_two() throws Exception {
		activityBookingDao.insert(new ActivityBooking("F1", FITNESS, null, date, 9, null), 20);
		activityBookingDao.insert(new ActivityBooking("F2", FITNESS, null, date, 9, null), 20);
		assertEquals(2, activityBookingDao.countBookedForSlot(FITNESS, null, date, 9));
	}

	// Kapaciteten er sat til 2, så det er databasens unikke nøgle, der stopper dobbeltbooking af banen
	@Test
	void testInsert_sameCourtSlot_exception() throws Exception {
		activityBookingDao.insert(new ActivityBooking("F1", TENNIS, COURT_1, date, 10, null), 1);
		ActivityBooking second = new ActivityBooking("F2", TENNIS, COURT_1, date, 10, null);
		assertThrows(ActivityUnavailableException.class, () -> activityBookingDao.insert(second, 2));
	}

	// Samme instruktør kan ikke bookes to gange i samme time
	@Test
	void testInsert_sameInstructorHour_exception() throws Exception {
		activityBookingDao.insert(new ActivityBooking("F1", TENNIS, COURT_1, date, 10, TENNIS_INSTRUCTOR), 1);
		ActivityBooking sameInstructor = new ActivityBooking("F2", TENNIS, COURT_2, date, 10, TENNIS_INSTRUCTOR);
		assertThrows(ActivityUnavailableException.class, () -> activityBookingDao.insert(sameInstructor, 1));
	}

	// Er der fuldt, rulles transaktionen tilbage, så der stadig kun er én booking
	@Test
	void testInsert_overCapacity_rollsBack() throws Exception {
		activityBookingDao.insert(new ActivityBooking("F1", FITNESS, null, date, 9, null), 1);
		ActivityBooking oneTooMany = new ActivityBooking("F2", FITNESS, null, date, 9, null);
		assertThrows(ActivityUnavailableException.class, () -> activityBookingDao.insert(oneTooMany, 1));
		assertEquals(1, activityBookingDao.countBookedForSlot(FITNESS, null, date, 9));
	}
}
