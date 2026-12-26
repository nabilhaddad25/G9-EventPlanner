package com.eventplanner.common.protocol;

import java.io.Serializable;

/**
 * Request box for ADD_GUEST (PB-22): a new guest for an event.
 */
public class AddGuestRequest implements Serializable {

	private static final long serialVersionUID = 1L;
	private final int eventId;
	private final String name;
	private final String phone;

	public AddGuestRequest(int eventId, String name, String phone) {
		this.eventId = eventId;
		this.name = name;
		this.phone = phone;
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

	@Override
	public String toString() {
		return "AddGuestRequest [eventId=" + eventId + ", name=" + name + ", phone=" + phone + "]";
	}
}
