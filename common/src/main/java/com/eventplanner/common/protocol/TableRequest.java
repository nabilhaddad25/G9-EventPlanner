package com.eventplanner.common.protocol;

import java.io.Serializable;

/**
 * Request box for ADD_TABLE and REMOVE_TABLE (PB-23). REMOVE_TABLE ignores seats.
 */
public class TableRequest implements Serializable {

	private static final long serialVersionUID = 1L;
	private final int eventId;
	private final int tableNumber;
	private final int seats;

	public TableRequest(int eventId, int tableNumber, int seats) {
		this.eventId = eventId;
		this.tableNumber = tableNumber;
		this.seats = seats;
	}

	public int getEventId() {
		return eventId;
	}

	public int getTableNumber() {
		return tableNumber;
	}

	public int getSeats() {
		return seats;
	}

	@Override
	public String toString() {
		return "TableRequest [eventId=" + eventId + ", tableNumber=" + tableNumber + ", seats=" + seats + "]";
	}
}
