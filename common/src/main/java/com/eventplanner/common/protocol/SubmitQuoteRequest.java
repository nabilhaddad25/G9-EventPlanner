package com.eventplanner.common.protocol;

import java.io.Serializable;

import com.eventplanner.common.entity.PriceQuote;

/**
 * Payload of SUBMIT_QUOTE: the negotiation and the new price quote
 * the vendor submits in it.
 */

public class SubmitQuoteRequest implements Serializable {
	private static final long serialVersionUID = 1L;
	private final int negotiationId;
	private final PriceQuote quote;

	public SubmitQuoteRequest(int negotiationId, PriceQuote quote) {
		this.negotiationId = negotiationId;
		this.quote = quote;
	}

	public int getNegotiationId() {
		return negotiationId;
	}

	public PriceQuote getQuote() {
		return quote;
	}

	@Override
	public String toString() {
		return "SubmitQuoteRequest [negotiationId=" + negotiationId + ", quote=" + quote + "]";
	}

}