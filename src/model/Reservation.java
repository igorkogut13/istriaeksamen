package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// En reservation af en lejlighed for et antal nætter
public class Reservation {
    // Id fra databasen. Er 0, indtil reservationen er gemt
    private int id;
    // Gæsten der reserverer
    private int guestId;
    // Lejlighedstypen gæsten ønsker (1 familie, 2 single)
    private int apartmentTypeId;
    // Den konkrete lejlighed. Findes først, når reservationen gemmes
    private int apartmentId;
    // Lejlighedens nummer, fx "F1"
    private String apartmentNumber;
    // Ankomstdagen
    private LocalDate arrivalDate;
    // Antal nætter
    private int nights;
    // Dagen fakturaen er lavet
    private LocalDate invoiceDate;
    // En ny reservation starter som forespurgt
    private ReservationStatus status = ReservationStatus.REQUESTED;
    // Pris for hele opholdet efter rabat
    private double totalPrice;
    // Depositum der skal betales
    private double deposit;
    // Individuel rabat i procent
    private double individualDiscountPercent;
    // En række pr. nat. ArrayList fordi nætterne kun tilføjes og gennemløbes i rækkefølge
    private List<ReservationNight> reservationNights = new ArrayList<>();

    // Laver en reservation og én nat for hver dag i opholdet
    public Reservation(int guestId, int apartmentTypeId, LocalDate arrivalDate, int nights,
            double individualDiscountPercent, double totalPrice) {
        this.guestId = guestId;
        this.apartmentTypeId = apartmentTypeId;
        this.arrivalDate = arrivalDate;
        this.nights = nights;
        this.individualDiscountPercent = individualDiscountPercent;
        this.totalPrice = totalPrice;
        // Fakturaen dateres i dag
        this.invoiceDate = LocalDate.now();
        // Ankomstdagen er første nat. Afrejsedagen er ikke en nat
        for (int i = 0; i < nights; i++) {
            addNight(arrivalDate.plusDays(i));
        }
    }

    // Tilføjer én nat til reservationen
    public void addNight(LocalDate nightDate) {
        reservationNights.add(new ReservationNight(nightDate));
    }

    // Depositum er halvdelen af prisen, afrundet til to decimaler
    public double depositOf() {
        deposit = PriceCalculator.money(totalPrice / 2.0);
        return deposit;
    }

    // Get- og set-metoder til felterne

    public int getId() {
        return id;
    }

    // Sættes af DAO'en, når databasen har givet reservationen et id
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

    // Sættes af DAO'en, når den har fundet en ledig lejlighed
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