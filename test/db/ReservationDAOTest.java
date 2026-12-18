package db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import model.Reservation;

// Tester at reservationer gemmes i databasen, og at dobbeltbooking bliver stoppet
class ReservationDAOTest {
	private static final int FAMILY_TYPE_ID = 1;
	private LocalDate arrivalDate = LocalDate.now().plusDays(30);

	private ReservationDAO reservationDao;

	// Kører før hver test: start med en ren database
	@BeforeEach
	void setUp() throws Exception {
		TestUtilitiesDB.resetDatabase();
		reservationDao = new ReservationDAO();
	}

	// En reservation på tre nætter gemmer tre rækker i ReservationNight
	@Test
	void testInsert_freeApartment_savesAllNights() throws Exception {
		Reservation reservation = reservationFor(1, 3);
		reservationDao.insert(reservation);
		assertTrue(reservation.getApartmentId() > 0);
		assertTrue(reservation.getId() > 0);
		assertEquals(3, countNightsForApartment(reservation.getApartmentId()));
	}

	// Den fjerde familiereservation bliver afvist, og der gemmes ingen reservation nummer 4
	@Test
	void testInsert_fourthFamily_exception() throws Exception {
		reservationDao.insert(reservationFor(1, 2));
		reservationDao.insert(reservationFor(1, 2));
		reservationDao.insert(reservationFor(1, 2));
		Reservation fourth = reservationFor(1, 2);
		assertThrows(ApartmentUnavailableException.class, () -> reservationDao.insert(fourth));
		assertNull(selectReservationStatus(4));
	}

	// Databasen selv afviser samme lejlighed og nat to gange (unik nøgle)
	@Test
	void testUniqueKey_sameApartmentAndNight_violation() throws Exception {
		Reservation reservation = reservationFor(1, 1);
		reservationDao.insert(reservation);
		try (Statement stmt = DBConnection.getInstance().getConnection().createStatement()) {
			// Lav en ekstra reservation direkte i SQL
			stmt.executeUpdate("INSERT INTO Reservation (guestId, apartmentId, invoiceDate, status, totalPrice, "
					+ "deposit, individualDiscountPercent) VALUES (2, 1, GETDATE(), 'CONFIRMED', 145, 72.5, 0)");
			// Prøv at give den samme lejlighed og nat som den første
			SQLException e = assertThrows(SQLException.class, () -> stmt.executeUpdate(
					"INSERT INTO ReservationNight (reservationId, apartmentId, nightDate) VALUES (2, 1, '" + arrivalDate
							+ "')"));
			assertTrue(DBConnection.isUniqueKeyViolation(e));
		}
	}

	// En ukendt gæst giver en fejl, og rollback sørger for, at ingen nætter bliver gemt
	@Test
	void testInsert_unknownGuest_nothingSaved() throws Exception {
		assertThrows(DataAccessException.class, () -> reservationDao.insert(reservationFor(999, 1)));
		assertEquals(0, countNightsForApartment(1));
	}

	// Nætterne tæller som reserveret, afrejsedagen gør ikke
	@Test
	void testHasReservation_nightsButNotDepartureDay() throws Exception {
		reservationDao.insert(reservationFor(1, 2));
		assertTrue(reservationDao.hasReservationOn("F1", arrivalDate.plusDays(1)));
		assertFalse(reservationDao.hasReservationOn("F1", arrivalDate.plusDays(2)));
	}

	// Hjælpemetode: laver en familiereservation til 145 pr. nat
	private Reservation reservationFor(int guestId, int nights) {
		Reservation reservation = new Reservation(guestId, FAMILY_TYPE_ID, arrivalDate, nights, 0, 145 * nights);
		reservation.depositOf();
		return reservation;
	}

	// Hjælpemetode: tæller nætter for en lejlighed direkte i databasen
	private int countNightsForApartment(int apartmentId) throws Exception {
		try (Statement stmt = DBConnection.getInstance().getConnection().createStatement()) {
			ResultSet rs = stmt
					.executeQuery("SELECT COUNT(*) AS n FROM ReservationNight WHERE apartmentId = " + apartmentId);
			rs.next();
			return rs.getInt("n");
		}
	}

	// Hjælpemetode: henter status for en reservation, eller null hvis den ikke findes
	private String selectReservationStatus(int reservationId) throws Exception {
		try (Statement stmt = DBConnection.getInstance().getConnection().createStatement()) {
			ResultSet rs = stmt.executeQuery("SELECT status FROM Reservation WHERE id = " + reservationId);
			return rs.next() ? rs.getString("status") : null;
		}
	}
}
