package model;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;


// En booking af en aktivitet (fx tennis eller fitness) for en lejlighed på en bestemt dato og time.
// Klassen indeholder reglerne for, hvornår en booking er tilladt.
public class ActivityBooking {
	// Id fra databasen. Er 0, indtil bookingen er gemt
	private int id;
	// Lejlighedens nummer, fx "F1"
	private String apartmentNumber;
	// Hvilken facilitet der bookes (1 tennis, 2 fitness osv.)
	private int facilityId;
	// Banen. Er null ved fitness, som ikke har baner
	private Integer courtId;
	// Instruktøren. Er null, hvis der ikke er bestilt instruktør
	private Integer instructorId;

	// Dagen for aktiviteten
	private LocalDate date;
	// Timen aktiviteten starter (en booking varer én time)
	private int startHour;
	// Faciliteterne åbner kl. 8
	private static final int OPENING_HOUR = 8;
	// Faciliteterne lukker kl. 20, så sidste starttid er kl. 19
	private static final int CLOSING_HOUR = 20;

	// Laver en ny booking ud fra det, gæsten har valgt
	public ActivityBooking(String apartmentNumber, int facilityId, Integer courtId, LocalDate date, int startHour,
			Integer instructorId) {
		this.apartmentNumber = apartmentNumber;
		this.facilityId = facilityId;
		this.courtId = courtId;
		this.instructorId = instructorId;
		this.date = date;
		this.startHour = startHour;
	}

	// Tjekker at starttiden ligger fra kl. 8 til og med kl. 19
	public boolean isWithinOpeningHours() {
		return startHour >= OPENING_HOUR && startHour < CLOSING_HOUR;

	}

	// Tjekker om lejligheden allerede har en booking i samme time.
	// Listen indeholder kun lejlighedens bookinger på samme dag, så det er nok at sammenligne timen.
	// Gennemløber listen én gang, så tiden vokser lineært med antal bookinger: O(n)
	public boolean overlapsAnyOf(List<ActivityBooking> existingBookings) {
	    for (ActivityBooking other : existingBookings) {
	        // Samme starttime betyder, at de to bookinger overlapper
	        if (other.startHour == startHour) {
	            return true;
	        }
	    }
	    // Ingen af de eksisterende bookinger ligger i samme time
	    return false;
	}

	// Tjekker at bookingen ligger højst 7 dage frem og mindst 1 time før start
	public boolean isWithinBookingWindow(LocalDateTime now) {
	    // Mere end 7 dage frem er ikke tilladt
	    if (isTooFarAhead(now)) {
	        return false;
	    }
	    // Mindre end 1 time før start er ikke tilladt
	    if (isTooLate(now)) {
	        return false;
	    }
	    return true;
	}

	// Sand hvis datoen ligger mere end 7 dage efter i dag
	private boolean isTooFarAhead(LocalDateTime now) {
	    LocalDate today = now.toLocalDate();
	    // Sidste dag, man må booke
	    LocalDate lastDay = today.plusDays(7);
	    return date.isAfter(lastDay);
	}

	// Sand hvis der er under 1 time til aktiviteten starter
	private boolean isTooLate(LocalDateTime now) {
	    // Med instruktør gælder reglen om dagen før i stedet (se isInstructorBookedInTime)
	    if (instructorId != null) {
	        return false;
	    }
	    // Tidspunktet aktiviteten starter
	    LocalDateTime start = date.atTime(startHour, 0);
	    // Tidligste tilladte start er 1 time fra nu
	    LocalDateTime earliestStart = now.plusHours(1);
	    return start.isBefore(earliestStart);
	}

	// En instruktør skal bookes senest dagen før aktiviteten
	public boolean isInstructorBookedInTime(LocalDateTime now) {
		// Uden instruktør er der ingen frist at overholde
		if (instructorId == null) {
		    return true;
		}
		LocalDate today = now.toLocalDate();
		// I dag skal ligge før aktivitetens dato
		return today.isBefore(date);
	}

	// Get- og set-metoder til felterne

	public int getId() {
	    return id;
	}

	// Sættes af DAO'en, når databasen har givet bookingen et id
	public void setId(int id) {
		this.id = id;
	}

	public String getApartmentNumber() {
		return apartmentNumber;
	}

	public int getFacilityId() {
		return facilityId;
	}

	public Integer getCourtId() {
		return courtId;
	}

	public Integer getInstructorId() {
		return instructorId;
	}

	public LocalDate getDate() {
		return date;
	}

	public int getStartHour() {
		return startHour;
	}
}
