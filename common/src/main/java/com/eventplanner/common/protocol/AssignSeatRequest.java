package com.eventplanner.common.protocol;

import java.io.Serializable;

/**
 * Request box for ASSIGN_SEAT (PB-23): seats a guest at a table.
 * tableNumber 0 takes the guest off the table.
 */
public class AssignSeatRequest implements Serializable {

	private static final long serialVersionUID = 1L;
	private final int eventId;
	private final int guestId;
	private final int tableNumber;

	public AssignSeatRequest(int eventId, int guestId, int tableNumber) {
		this.eventId = eventId;
		this.guestId = guestId;
		this.tableNumber = tableNumber;
	}

	public int getEventId() {
		return eventId;
	}

	public int getGuestId() {
		return guestId;
	}

	public int getTableNumber() {
		return tableNumber;
	}

	@Override
	public String toString() {
		return "AssignSeatRequest [eventId=" + eventId + ", guestId=" + guestId + ", tableNumber=" + tableNumber + "]";
	}
}
