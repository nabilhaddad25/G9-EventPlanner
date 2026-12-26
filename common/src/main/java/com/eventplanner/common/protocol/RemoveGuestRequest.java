package com.eventplanner.common.protocol;

import java.io.Serializable;

/**
 * Request box for REMOVE_GUEST (PB-22).
 */
public class RemoveGuestRequest implements Serializable {

	private static final long serialVersionUID = 1L;
	private final int eventId;
	private final int guestId;

	public RemoveGuestRequest(int eventId, int guestId) {
		this.eventId = eventId;
		this.guestId = guestId;
	}

	public int getEventId() {
		return eventId;
	}

	public int getGuestId() {
		return guestId;
	}

	@Override
	public String toString() {
		return "RemoveGuestRequest [eventId=" + eventId + ", guestId=" + guestId + "]";
	}
}
