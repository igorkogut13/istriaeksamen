package model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Tester prisberegningen uden database
class PriceCalculatorTest {
	private List<Double> threeNights;
	private PriceCalculator calculator;

	// Kører før hver test: tre nætter á 145
	@BeforeEach
	void setUp() {
		threeNights = Arrays.asList(145.0, 145.0, 145.0);
		calculator = new PriceCalculator();
	}

	// Ingen rabat: 3 x 145 = 435
	@Test
	void testCalculatePrice_noDiscount_435() {
		double result = calculator.calculatePrice(threeNights, 0);
		assertEquals(435.0, result, 0.001);
	}

	// 10 % rabat: 435 - 43,50 = 391,50
	@Test
	void testCalculatePrice_tenPercent_391point5() {
		double result = calculator.calculatePrice(threeNights, 10);
		assertEquals(391.5, result, 0.001);
	}

	// Grænseværdi: 100 % rabat giver 0
	@Test
	void testCalculatePrice_hundredPercent_zero() {
		double result = calculator.calculatePrice(threeNights, 100);
		assertEquals(0.0, result, 0.001);
	}

	// To sæsoner: 145 + 145 + 200 = 490
	@Test
	void testCalculatePrice_twoSeasons_490() {
		double result = calculator.calculatePrice(Arrays.asList(145.0, 145.0, 200.0), 0);
		assertEquals(490.0, result, 0.001);
	}

	// Prisen rundes af til to decimaler
	@Test
	void testCalculatePrice_rounding_twoDecimals() {
		double result = calculator.calculatePrice(Arrays.asList(145.0), 33.33);
		assertEquals(96.67, result, 0.0001);
	}

	// Grænseværdi: lige under 0 % er ikke tilladt
	@Test
	void testCalculatePrice_negativeDiscount_exception() {
		assertThrows(IllegalArgumentException.class, () -> calculator.calculatePrice(threeNights, -0.01));
	}

	// Grænseværdi: lige over 100 % er ikke tilladt
	@Test
	void testCalculatePrice_overHundred_exception() {
		assertThrows(IllegalArgumentException.class, () -> calculator.calculatePrice(threeNights, 100.01));
	}
}
