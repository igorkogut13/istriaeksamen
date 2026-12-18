package model;

import java.time.LocalDate;

// Én nat i en reservation. I databasen er (lejlighed, nat) unik, så samme lejlighed ikke kan dobbeltbookes
public class ReservationNight {

    // Datoen for natten
    private LocalDate nightDate;

    public ReservationNight(LocalDate nightDate) {
        this.nightDate = nightDate;
    }

    public LocalDate getNightDate() {
        return nightDate;
    }
}
