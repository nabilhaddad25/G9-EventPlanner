package com.eventplanner.common.protocol;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;

import com.eventplanner.common.entity.Guest;

/**
 * Payload of GUEST_EVENT (PB-22): what one guest may see about the event.
 * location and startTime are null when the customer chose to hide them or did
 * not set them yet, so hidden details never leave the server.
 */
public class GuestEventDetails implements Serializable {

	private static final long serialVersionUID = 1L;
	private final String title;
	private final LocalDate fromDate;
	private final LocalDate toDate;
	private final LocalTime startTime;
	private final String location;
	private final String welcomeText;
	private final boolean companionsAllowed;
	private final Guest guest;
	private final String seat;

	public GuestEventDetails(String title, LocalDate fromDate, LocalDate toDate, LocalTime startTime, String location,
			String welcomeText, boolean companionsAllowed, Guest guest, String seat) {
		this.title = title;
		this.fromDate = fromDate;
		this.toDate = toDate;
		this.startTime = startTime;
		this.location = location;
		this.welcomeText = welcomeText;
		this.companionsAllowed = companionsAllowed;
		this.guest = guest;
		this.seat = seat;
	}

	public String getTitle() {
		return title;
	}

	public LocalDate getFromDate() {
		return fromDate;
	}

	public LocalDate getToDate() {
		return toDate;
	}

	public LocalTime getStartTime() {
		return startTime;
	}

	public String getLocation() {
		return location;
	}

	public String getWelcomeText() {
		return welcomeText;
	}

	public boolean isCompanionsAllowed() {
		return companionsAllowed;
	}

	public Guest getGuest() {
		return guest;
	}

	/** Text about the guest's table, for example "שולחן 5". */
	public String getSeat() {
		return seat;
	}

	@Override
	public String toString() {
		return "GuestEventDetails [title=" + title + ", guest=" + guest + ", seat=" + seat + "]";
	}
}
