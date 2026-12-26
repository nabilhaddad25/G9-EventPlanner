package com.eventplanner.common.entity;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/**
 * A guest invited to an event (SUC-25 to SUC-27): name, phone, the answer to
 * the invitation and how many companions come along.
 */
// the full name of the annotation, because Table in this package is a table with seats
@Entity
@jakarta.persistence.Table(name = "guests")
public class Guest implements Serializable {

	private static final long serialVersionUID = 1L;
	public static final int MAX_COMPANIONS = 10;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private int id;

	@Column(name = "event_id")
	private int eventId;

	private String name;

	private String phone;

	@Enumerated(EnumType.STRING)
	private RsvpStatus rsvp;

	private int companions;

	/** Needed by the ORM. */
	protected Guest() {
	}

	public Guest(int id, int eventId, String name, String phone, RsvpStatus rsvp, int companions) {
		this.id = id;
		this.eventId = eventId;
		this.name = name;
		this.phone = phone;
		this.rsvp = rsvp;
		this.companions = companions;
	}

	/** Saves the guest's answer. A guest who does not come has no companions. */
	public void respond(boolean attending, int companions) {
		if (companions < 0 || companions > MAX_COMPANIONS) {
			throw new IllegalArgumentException("מספר המלווים צריך להיות בין 0 ל-" + MAX_COMPANIONS);
		}
		this.rsvp = attending ? RsvpStatus.ATTENDING : RsvpStatus.NOT_ATTENDING;
		this.companions = attending ? companions : 0;
	}

	/** The guest and the companions; 0 for a guest who did not confirm. */
	public int getSeatsNeeded() {
		return rsvp == RsvpStatus.ATTENDING ? 1 + companions : 0;
	}

	public int getId() {
		return id;
	}

	public void setId(int id) {
		this.id = id;
	}

	public int getEventId() {
		return eventId;
	}

	public String getName() {
		return name;
	}

	public String getPhone() {
		return phone;
	}

	public RsvpStatus getRsvp() {
		return rsvp;
	}

	public void setRsvp(RsvpStatus rsvp) {
		this.rsvp = rsvp;
	}

	public int getCompanions() {
		return companions;
	}

	public void setCompanions(int companions) {
		this.companions = companions;
	}

	@Override
	public String toString() {
		return "Guest [id=" + id + ", eventId=" + eventId + ", name=" + name + ", rsvp=" + rsvp + ", companions="
				+ companions + "]";
	}
}
