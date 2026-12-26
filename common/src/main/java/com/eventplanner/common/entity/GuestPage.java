package com.eventplanner.common.entity;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/**
 * The guest page of an event (SUC-23): the code the customer shares with the
 * guests, a welcome text, and which details the guests may see.
 */
// the full name of the annotation, because Table in this package is a table with seats
@Entity
@jakarta.persistence.Table(name = "guest_pages")
public class GuestPage implements Serializable {

	private static final long serialVersionUID = 1L;

	// an event has one guest page, so the event's id is also the page's id
	@Id
	@Column(name = "event_id")
	private int eventId;

	@Column(name = "link_token")
	private String linkToken; // null until the page is saved for the first time

	@Column(name = "welcome_text")
	private String welcomeText;

	@Column(name = "show_location")
	private boolean showLocation;

	@Column(name = "show_time")
	private boolean showTime;

	@Column(name = "companions_allowed")
	private boolean companionsAllowed;

	/** Needed by the ORM. */
	protected GuestPage() {
	}

	public GuestPage(int eventId, String linkToken, String welcomeText, boolean showLocation, boolean showTime,
			boolean companionsAllowed) {
		this.eventId = eventId;
		this.linkToken = linkToken;
		this.welcomeText = welcomeText;
		this.showLocation = showLocation;
		this.showTime = showTime;
		this.companionsAllowed = companionsAllowed;
	}

	/** Takes the settings of the other page. The code never changes, so old invitations keep working. */
	public void updateSettings(GuestPage other) {
		this.welcomeText = other.welcomeText;
		this.showLocation = other.showLocation;
		this.showTime = other.showTime;
		this.companionsAllowed = other.companionsAllowed;
	}

	public int getEventId() {
		return eventId;
	}

	/** The desktop version has no web address, so the guest types this code. */
	public String getLink() {
		return linkToken;
	}

	public void setLinkToken(String linkToken) {
		this.linkToken = linkToken;
	}

	public String getWelcomeText() {
		return welcomeText;
	}

	public boolean isShowLocation() {
		return showLocation;
	}

	public boolean isShowTime() {
		return showTime;
	}

	public boolean isCompanionsAllowed() {
		return companionsAllowed;
	}

	@Override
	public String toString() {
		return "GuestPage [eventId=" + eventId + ", showLocation=" + showLocation + ", showTime=" + showTime
				+ ", companionsAllowed=" + companionsAllowed + "]";
	}
}
