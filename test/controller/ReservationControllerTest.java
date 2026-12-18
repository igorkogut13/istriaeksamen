package controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import db.ApartmentUnavailableException;
import db.TestUtilitiesDB;
import model.Reservation;
import model.ReservationStatus;

// Tester "Opret reservation" mod testdatabasen
class ReservationControllerTest {
	// Lejlighedstype 1 er familie. Der er tre familielejligheder i testdataene
	private static final int FAMILY = 1;
	private static final int GUEST = 1;
	private LocalDate arrivalDate = LocalDate.now().plusDays(30);

	private ReservationController controller;

	// Kører før hver test: start med en ren database
	@BeforeEach
	void setUp() throws Exception {
		TestUtilitiesDB.resetDatabase();
		controller = new ReservationController();
	}

	// Tre nætter á 145 med 10 % rabat giver 391,50 og depositum 195,75
	@Test
	void testCreate_threeNightsTenPercent_confirmed() throws Exception {
		Reservation reservation = controller.createReservation(GUEST, FAMILY, arrivalDate, 3, 10);
		assertEquals(391.5, reservation.getTotalPrice(), 0.001);
		assertEquals(195.75, reservation.getDeposit(), 0.001);
		assertTrue(reservation.getId() > 0);
		assertTrue(reservation.getApartmentId() > 0);
		assertEquals(3, reservation.getNights().size());
		assertEquals("F1", reservation.getApartmentNumber());
		assertEquals(ReservationStatus.CONFIRMED, reservation.getStatus());
	}

	// Der er tre familielejligheder, så den fjerde reservation samme nat bliver afvist
	@Test
	void testCreate_fourthFamily_exception() throws Exception {
		controller.createReservation(GUEST, FAMILY, arrivalDate, 1, 0);
		controller.createReservation(GUEST, FAMILY, arrivalDate, 1, 0);
		controller.createReservation(GUEST, FAMILY, arrivalDate, 1, 0);
		assertThrows(ApartmentUnavailableException.class,
				() -> controller.createReservation(GUEST, FAMILY, arrivalDate, 1, 0));
	}

	// Nul nætter er ikke tilladt
	@Test
	void testCreate_zeroNights_exception() {
		assertThrows(IllegalArgumentException.class, () -> controller.createReservation(GUEST, FAMILY, arrivalDate, 0, 0));
	}

	// Grænseværdi: i går bliver afvist, i dag er tilladt
	@Test
	void testCreate_yesterdayRejected_todayAccepted() throws Exception {
		LocalDate today = LocalDate.now();
		assertThrows(IllegalArgumentException.class,
				() -> controller.createReservation(GUEST, FAMILY, today.minusDays(1), 1, 0));
		assertTrue(controller.createReservation(GUEST, FAMILY, today, 1, 0).getId() > 0);
	}

	// Samtidighed: to tråde vil have den sidste ledige familielejlighed. Kun den ene må få den
	@Test
	void testCreate_twoThreads_onlyOneGetsTheApartment() throws Exception {
		// To af de tre lejligheder er taget, så der er én tilbage
		controller.createReservation(GUEST, FAMILY, arrivalDate, 2, 0);
		controller.createReservation(GUEST, FAMILY, arrivalDate, 2, 0);
		BookingThread first = new BookingThread();
		BookingThread second = new BookingThread();
		// Start begge tråde og vent på, at de er færdige
		first.start();
		second.start();
		first.join();
		second.join();
		// Præcis én fik lejligheden, og præcis én blev afvist
		assertTrue(first.gotApartment != second.gotApartment);
		assertTrue(first.wasRejected != second.wasRejected);
	}

	// En tråd der prøver at reservere og husker, hvordan det gik
	private class BookingThread extends Thread {
		private boolean gotApartment = false;
		private boolean wasRejected = false;

		public void run() {
			try {
				controller.createReservation(GUEST, FAMILY, arrivalDate, 2, 0);
				gotApartment = true;
			} catch (ApartmentUnavailableException e) {
				wasRejected = true;
			} catch (Exception e) {
				// Andre fejl skrives ud, så testen fejler synligt
				e.printStackTrace();
			}
		}
	}
}
