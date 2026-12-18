package controller;

import java.time.LocalDate;
import java.util.List;

import db.ApartmentUnavailableException;
import db.DBConnection;
import db.DataAccessException;
import db.ReservationDAO;
import db.SeasonPriceDAO;
import model.PriceCalculator;
import model.Reservation;

// Styrer use casen "Opret reservation": finder prisen, regner depositum og gemmer reservationen
public class ReservationController {
    private SeasonPriceDAO seasonPriceDao;
    private PriceCalculator priceCalculator;
    private ReservationDAO reservationDao;

    public ReservationController() {
        seasonPriceDao = new SeasonPriceDAO();
        priceCalculator = new PriceCalculator();
        reservationDao = new ReservationDAO();
    }

    // Opretter en reservation og returnerer den med lejlighed, pris og depositum
    public Reservation createReservation(int guestId, int apartmentTypeId, LocalDate arrivalDate, int nights,
            double individualDiscountPercent) throws DataAccessException, ApartmentUnavailableException {
        // Opholdet skal være mindst én nat
        if (nights < 1) {
            throw new IllegalArgumentException("The stay must be at least one night.");
        }
        // Man kan ikke reservere bagud i tiden. I dag er tilladt
        if (arrivalDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("The arrival date cannot be in the past.");
        }
        // Kun én tråd ad gangen bruger den fælles databaseforbindelse
        synchronized (DBConnection.class) {
            // Prisen for hver nat efter sæson
            List<Double> pricesPerNight = seasonPriceDao.findPricesPerNight(apartmentTypeId, arrivalDate, nights);
            // Samlet pris med rabat
            double price = priceCalculator.calculatePrice(pricesPerNight, individualDiscountPercent);
            Reservation reservation = new Reservation(guestId, apartmentTypeId, arrivalDate, nights,
                    individualDiscountPercent, price);
            // Regn depositum (halvdelen af prisen)
            reservation.depositOf();
            // Find en ledig lejlighed og gem reservationen
            reservationDao.insert(reservation);
            return reservation;
        }
    }
}
