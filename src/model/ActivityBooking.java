package model;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;


public class ActivityBooking {
	private int id;
	private String apartmentNumber;
	private int facilityId;
	private Integer courtId;
	private Integer instructorId;
	
	private LocalDate date;
	private int startHour;
	private static final int OPENING_HOUR = 8;
	private static final int CLOSING_HOUR = 20;
	
	public ActivityBooking(String apartmentNumber, int facilityId, Integer courtId, LocalDate date, int startHour,
			Integer instructorId) {
		this.apartmentNumber = apartmentNumber;
		this.facilityId = facilityId;
		this.courtId = courtId;
		this.instructorId = instructorId;
		this.date = date;
		this.startHour = startHour;
	}

	public boolean isWithinOpeningHours() {
		return startHour >= OPENING_HOUR && startHour < CLOSING_HOUR;
	
	}

	public boolean overlapsAnyOf(List<ActivityBooking> existingBookings) {
	    for (ActivityBooking other : existingBookings) {
	        if (other.startHour == startHour) {
	            return true;
	        }
	    }
	    return false;
	}
	
	public boolean isWithinBookingWindow(LocalDateTime now) {
	    if (isTooFarAhead(now)) {
	        return false;
	    }
	    if (isTooLate(now)) {
	        return false;
	    }
	    return true;
	}
	
	private boolean isTooFarAhead(LocalDateTime now) {
	    LocalDate today = now.toLocalDate();
	    LocalDate lastDay = today.plusDays(7);
	    return date.isAfter(lastDay);
	}
	
	private boolean isTooLate(LocalDateTime now) {
	    if (instructorId != null) {
	        return false;
	    }
	    LocalDateTime start = date.atTime(startHour, 0);
	    LocalDateTime earliestStart = now.plusHours(1);
	    return start.isBefore(earliestStart);
	}

	public boolean isInstructorBookedInTime(LocalDateTime now) {
		if (instructorId == null) {
		    return true;
		}
		LocalDate today = now.toLocalDate();
		return today.isBefore(date);
	}

	public int getId() {
	    return id;
	}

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
