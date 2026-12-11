package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Reservation {
    private int id;
    private int guestId;
    private int apartmentTypeId;
    private int apartmentId;
    private String apartmentNumber;
    private LocalDate arrivalDate;
    private int nights;
    private LocalDate invoiceDate;
    private ReservationStatus status = ReservationStatus.REQUESTED;
    private double totalPrice;
    private double deposit;
    private double individualDiscountPercent;
    private List<ReservationNight> reservationNights = new ArrayList<>();

    public Reservation(int guestId, int apartmentTypeId, LocalDate arrivalDate, int nights,
            double individualDiscountPercent, double totalPrice) {
        this.guestId = guestId;
        this.apartmentTypeId = apartmentTypeId;
        this.arrivalDate = arrivalDate;
        this.nights = nights;
        this.individualDiscountPercent = individualDiscountPercent;
        this.totalPrice = totalPrice;
        this.invoiceDate = LocalDate.now();
        for (int i = 0; i < nights; i++) {
            addNight(arrivalDate.plusDays(i));
        }
    }

    public void addNight(LocalDate nightDate) {
        reservationNights.add(new ReservationNight(nightDate));
    }

    public double depositOf() {
        deposit = PriceCalculator.money(totalPrice / 2.0);
        return deposit;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getGuestId() {
        return guestId;
    }

    public int getApartmentTypeId() {
        return apartmentTypeId;
    }

    public int getApartmentId() {
        return apartmentId;
    }

    public String getApartmentNumber() {
        return apartmentNumber;
    }

    public void setApartment(int apartmentId, String apartmentNumber) {
        this.apartmentId = apartmentId;
        this.apartmentNumber = apartmentNumber;
    }

    public LocalDate getArrivalDate() {
        return arrivalDate;
    }

    public LocalDate getInvoiceDate() {
        return invoiceDate;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public void setStatus(ReservationStatus status) {
        this.status = status;
    }

    public double getTotalPrice() {
        return totalPrice;
    }

    public double getDeposit() {
        return deposit;
    }

    public double getIndividualDiscountPercent() {
        return individualDiscountPercent;
    }

    public List<ReservationNight> getNights() {
        return reservationNights;
    }
}