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

public class ReservationController {
    private SeasonPriceDAO seasonPriceDao;
    private PriceCalculator priceCalculator;
    private ReservationDAO reservationDao;

    public ReservationController() {
        seasonPriceDao = new SeasonPriceDAO();
        priceCalculator = new PriceCalculator();
        reservationDao = new ReservationDAO();
    }

    public Reservation createReservation(int guestId, int apartmentTypeId, LocalDate arrivalDate, int nights,
            double individualDiscountPercent) throws DataAccessException, ApartmentUnavailableException {
        if (nights < 1) {
            throw new IllegalArgumentException("The stay must be at least one night.");
        }
        if (arrivalDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("The arrival date cannot be in the past.");
        }
        synchronized (DBConnection.class) {
            List<Double> pricesPerNight = seasonPriceDao.findPricesPerNight(apartmentTypeId, arrivalDate, nights);
            double price = priceCalculator.calculatePrice(pricesPerNight, individualDiscountPercent);
            Reservation reservation = new Reservation(guestId, apartmentTypeId, arrivalDate, nights,
                    individualDiscountPercent, price);
            reservation.depositOf();
            reservationDao.insert(reservation);
            return reservation;
        }
    }
}
