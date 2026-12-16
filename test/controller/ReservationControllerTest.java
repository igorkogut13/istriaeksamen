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

class ReservationControllerTest {
	private static final int FAMILY = 1;
	private static final int GUEST = 1;
	private LocalDate arrivalDate = LocalDate.now().plusDays(30);

	private ReservationController controller;

	@BeforeEach
	void setUp() throws Exception {
		TestUtilitiesDB.resetDatabase();
		controller = new ReservationController();
	}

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

	@Test
	void testCreate_fourthFamily_exception() throws Exception {
		controller.createReservation(GUEST, FAMILY, arrivalDate, 1, 0);
		controller.createReservation(GUEST, FAMILY, arrivalDate, 1, 0);
		controller.createReservation(GUEST, FAMILY, arrivalDate, 1, 0);
		assertThrows(ApartmentUnavailableException.class,
				() -> controller.createReservation(GUEST, FAMILY, arrivalDate, 1, 0));
	}

	@Test
	void testCreate_zeroNights_exception() {
		assertThrows(IllegalArgumentException.class, () -> controller.createReservation(GUEST, FAMILY, arrivalDate, 0, 0));
	}

	@Test
	void testCreate_yesterdayRejected_todayAccepted() throws Exception {
		LocalDate today = LocalDate.now();
		assertThrows(IllegalArgumentException.class,
				() -> controller.createReservation(GUEST, FAMILY, today.minusDays(1), 1, 0));
		assertTrue(controller.createReservation(GUEST, FAMILY, today, 1, 0).getId() > 0);
	}

	@Test
	void testCreate_twoThreads_onlyOneGetsTheApartment() throws Exception {
		controller.createReservation(GUEST, FAMILY, arrivalDate, 2, 0);
		controller.createReservation(GUEST, FAMILY, arrivalDate, 2, 0);
		BookingThread first = new BookingThread();
		BookingThread second = new BookingThread();
		first.start();
		second.start();
		first.join();
		second.join();
		assertTrue(first.gotApartment != second.gotApartment);
		assertTrue(first.wasRejected != second.wasRejected);
	}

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
				e.printStackTrace();
			}
		}
	}
}
