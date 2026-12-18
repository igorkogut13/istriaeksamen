package db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Statement;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Tester at sæsonprisen findes for hver nat
class SeasonPriceDAOTest {
	private static final int FAMILY_TYPE_ID = 1;

	private SeasonPriceDAO seasonPriceDao;

	// Kører før hver test: start med en ren database
	@BeforeEach
	void setUp() throws Exception {
		TestUtilitiesDB.resetDatabase();
		seasonPriceDao = new SeasonPriceDAO();
	}

	// Tre nætter i samme sæson giver tre gange 145
	@Test
	void testFindPrices_threeNights_145each() throws Exception {
		List<Double> result = seasonPriceDao.findPricesPerNight(FAMILY_TYPE_ID, LocalDate.of(2027, 6, 1), 3);
		assertEquals(Arrays.asList(145.0, 145.0, 145.0), result);
	}

	// Et ophold hen over to sæsoner får hver nats egen pris
	@Test
	void testFindPrices_twoSeasons_145then200() throws Exception {
		try (Statement stmt = DBConnection.getInstance().getConnection().createStatement()) {
			// Lad den første sæson slutte 30. juni og læg en dyrere sæson ind fra 1. juli
			stmt.executeUpdate("UPDATE SeasonPrice SET endDate = '2027-06-30' WHERE apartmentTypeId = 1");
			stmt.executeUpdate("INSERT INTO SeasonPrice (apartmentTypeId, startDate, endDate, pricePerNight) "
					+ "VALUES (1, '2027-07-01', '2027-08-31', 200)");
		}
		List<Double> result = seasonPriceDao.findPricesPerNight(FAMILY_TYPE_ID, LocalDate.of(2027, 6, 30), 2);
		assertEquals(Arrays.asList(145.0, 200.0), result);
	}

	// En lejlighedstype uden pris giver en fejl
	@Test
	void testFindPrices_unknownType_exception() {
		assertThrows(DataAccessException.class,
				() -> seasonPriceDao.findPricesPerNight(999, LocalDate.of(2027, 6, 1), 1));
	}
}
