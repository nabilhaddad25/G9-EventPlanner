package com.eventplanner.common.protocol;

import java.io.Serializable;

/**
 * Payload of ACCEPT_QUOTE: the negotiation whose latest quote is accepted
 * and the customer who accepts it. The server creates an order from it.
 */

public class AcceptQuoteRequest implements Serializable {
	private static final long serialVersionUID = 1L;
	private final int negotiationId;
	private final int customerId;

	public AcceptQuoteRequest(int negotiationId, int customerId) {
		this.negotiationId = negotiationId;
		this.customerId = customerId;
	}

	public int getNegotiationId() {
		return negotiationId;
	}

	public int getCustomerId() {
		return customerId;
	}

	@Override
	public String toString() {
		return "AcceptQuoteRequest [negotiationId=" + negotiationId + ", customerId=" + customerId + "]";
	}

}
