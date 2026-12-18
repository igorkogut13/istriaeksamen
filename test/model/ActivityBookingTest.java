package model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

// Tester reglerne i ActivityBooking uden database. "Nu" gives med som parameter, så testene altid giver samme resultat
class ActivityBookingTest {
	private static final int FACILITY_ID = 1;
	private static final int COURT_ID = 1;

	// Timen efter en eksisterende booking overlapper ikke
	@Test
	void testOverlaps_nextHour_false() {
		ActivityBooking existing = booking(LocalDate.of(2027, 6, 10), 10, null);
		ActivityBooking next = booking(LocalDate.of(2027, 6, 10), 11, null);
		boolean result = next.overlapsAnyOf(Arrays.asList(existing));
		assertFalse(result);
	}

	// Samme time overlapper
	@Test
	void testOverlaps_sameHour_true() {
		ActivityBooking existing = booking(LocalDate.of(2027, 6, 10), 10, null);
		ActivityBooking same = booking(LocalDate.of(2027, 6, 10), 10, null);
		boolean result = same.overlapsAnyOf(Arrays.asList(existing));
		assertTrue(result);
	}

	// Grænseværdi: præcis 7 dage frem er tilladt
	@Test
	void testBookingWindow_sevenDays_true() {
		LocalDateTime now = LocalDateTime.of(2027, 1, 1, 8, 0);
		ActivityBooking booking = booking(now.toLocalDate().plusDays(7), 12, null);
		assertTrue(booking.isWithinBookingWindow(now));
	}

	// Grænseværdi: 8 dage frem er for langt
	@Test
	void testBookingWindow_eightDays_false() {
		LocalDateTime now = LocalDateTime.of(2027, 1, 1, 8, 0);
		ActivityBooking booking = booking(now.toLocalDate().plusDays(8), 12, null);
		assertFalse(booking.isWithinBookingWindow(now));
	}

	// 61 minutter før start er tilladt
	@Test
	void testBookingWindow_61minutes_true() {
		LocalDateTime now = LocalDateTime.of(2027, 1, 1, 9, 59);
		ActivityBooking booking = booking(now.toLocalDate(), 11, null);
		assertTrue(booking.isWithinBookingWindow(now));
	}

	// Grænseværdi: præcis 60 minutter før start er tilladt
	@Test
	void testBookingWindow_exactly60minutes_true() {
		LocalDateTime now = LocalDateTime.of(2027, 1, 1, 10, 0);
		ActivityBooking booking = booking(now.toLocalDate(), 11, null);
		assertTrue(booking.isWithinBookingWindow(now));
	}

	// 59 minutter før start er for sent
	@Test
	void testBookingWindow_59minutes_false() {
		LocalDateTime now = LocalDateTime.of(2027, 1, 1, 10, 1);
		ActivityBooking booking = booking(now.toLocalDate(), 11, null);
		assertFalse(booking.isWithinBookingWindow(now));
	}

	// Instruktør booket dagen før er tilladt
	@Test
	void testInstructor_dayBefore_true() {
		LocalDate bookingDate = LocalDate.of(2027, 1, 2);
		LocalDateTime now = bookingDate.minusDays(1).atTime(12, 0);
		ActivityBooking booking = booking(bookingDate, 12, 1);
		assertTrue(booking.isInstructorBookedInTime(now));
	}

	// Instruktør booket samme dag er for sent
	@Test
	void testInstructor_sameDay_false() {
		LocalDate bookingDate = LocalDate.of(2027, 1, 2);
		LocalDateTime now = bookingDate.atTime(8, 0);
		ActivityBooking booking = booking(bookingDate, 12, 1);
		assertFalse(booking.isInstructorBookedInTime(now));
	}

	// Grænseværdier for åbningstiden: 7 og 20 afvises, 8 og 19 er tilladt
	@Test
	void testOpeningHours_from8to19() {
		assertFalse(booking(LocalDate.of(2027, 1, 2), 7, null).isWithinOpeningHours());
		assertTrue(booking(LocalDate.of(2027, 1, 2), 8, null).isWithinOpeningHours());
		assertTrue(booking(LocalDate.of(2027, 1, 2), 19, null).isWithinOpeningHours());
		assertFalse(booking(LocalDate.of(2027, 1, 2), 20, null).isWithinOpeningHours());
	}

	// Hjælpemetode: laver en tennisbooking for F1
	private ActivityBooking booking(LocalDate date, int hour, Integer instructorId) {
		return new ActivityBooking("F1", FACILITY_ID, COURT_ID, date, hour, instructorId);
	}
}
