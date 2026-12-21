package com.eventplanner.common.protocol;

import java.io.Serializable;

/**
 * Payload of START_NEGOTIATION: the customer, vendor and event
 * of the negotiation to open.
 */
public class StartNegotiationRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private final int customerId;
	private final int vendorId;
	private final int eventId;

	public StartNegotiationRequest(int customerId, int vendorId, int eventId) {
		this.customerId = customerId;
		this.vendorId = vendorId;
		this.eventId = eventId;
	}

	public int getCustomerId() {
		return customerId;
	}

	public int getVendorId() {
		return vendorId;
	}

	public int getEventId() {
		return eventId;
	}

	@Override
	public String toString() {
		return "StartNegotiationRequest{customerId=" + customerId + ", vendorId=" + vendorId + ", eventId=" + eventId + '}';
	}
}