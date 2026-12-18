package model;

import java.util.List;


// Regner prisen for et ophold ud fra prisen for hver nat og en individuel rabat
public class PriceCalculator {

	// Lægger prisen for alle nætter sammen og trækker rabatten (i procent) fra
	public double calculatePrice(List<Double> pricesPerNight, double individualDiscountPercent) {
		// Rabatten skal ligge mellem 0 og 100 procent
		if (individualDiscountPercent <0 || individualDiscountPercent>100 ) {
			throw new IllegalArgumentException("The discount must be between 0 and 100.");
		}


        // Samlet pris før rabat
        double price = 0;
        // Hver nat kan have sin egen pris, fordi nætterne kan ligge i forskellige sæsoner
        for (double pricePerNight : pricesPerNight) {
            price += pricePerNight;
        }
        // Træk rabatten fra og rund af til hele øre
        return money(price - (price * individualDiscountPercent / 100.0));
    }

    // Runder et beløb af til to decimaler
    static double money(double amount) {
        return Math.round(amount * 100.0) / 100.0;
    }
}