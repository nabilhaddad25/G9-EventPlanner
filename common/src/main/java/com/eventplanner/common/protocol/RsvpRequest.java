package com.eventplanner.common.protocol;

import java.io.Serializable;

/**
 * Request box for SUBMIT_RSVP (PB-22). It has no guest id: the server remembers
 * which guest entered on this connection, so nobody can answer for another guest.
 */
public class RsvpRequest implements Serializable {

	private static final long serialVersionUID = 1L;
	private final boolean attending;
	private final int companions;

	public RsvpRequest(boolean attending, int companions) {
		this.attending = attending;
		this.companions = companions;
	}

	public boolean isAttending() {
		return attending;
	}

	public int getCompanions() {
		return companions;
	}

	@Override
	public String toString() {
		return "RsvpRequest [attending=" + attending + ", companions=" + companions + "]";
	}
}
