package model;

import java.time.LocalDate;

public class ReservationNight {

    private LocalDate nightDate;

    public ReservationNight(LocalDate nightDate) {
        this.nightDate = nightDate;
    }

    public LocalDate getNightDate() {
        return nightDate;
    }
}
