package model;

import java.util.List;


public class PriceCalculator {

	public double calculatePrice(List<Double> pricesPerNight, double individualDiscountPercent) {
		if (individualDiscountPercent <0 || individualDiscountPercent>100 ) {
			throw new IllegalArgumentException("The discount must be between 0 and 100.");
		}


        double price = 0;
        for (double pricePerNight : pricesPerNight) {
            price += pricePerNight;
        }
        return money(price - (price * individualDiscountPercent / 100.0));
    }

    static double money(double amount) {
        return Math.round(amount * 100.0) / 100.0;
    }
}