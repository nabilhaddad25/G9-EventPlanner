package com.eventplanner.common.entity;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * A negotiation between a customer and a vendor about one event (SUC-10).
 * Holds the chat messages and every version of the price quote.
 * Status: OPEN -> AGREED (quote accepted) or ENDED_NO_DEAL.
 */
public class Negotiation implements Serializable {

	private static final long serialVersionUID = 1L;
	private int id;
	private NegotiationStatus status;
	private int vendorId;
	private int eventId;
	private List<ChatMessage> messages;
	private List<PriceQuote> quotes;
	public Negotiation(int id,  int vendorId, int eventId) {
		this.id = id;
		this.vendorId = vendorId;
		this.eventId = eventId;
		this.status = NegotiationStatus.OPEN;
		this.messages = new ArrayList<>();
		this.quotes = new ArrayList<>();
	
	}
	public int getId() {
		return id;
	}
	public NegotiationStatus getStatus() {
		return status;
	}
	public int getVendorId() {
		return vendorId;
	}
	public int getEventId() {
		return eventId;
	}
	public List<ChatMessage> getMessages() {
		return messages;
	}
	public List<PriceQuote> getQuotes() {
		return quotes;
	}
	public void setId(int id) {
		this.id= id;
	}
	public void setStatus(NegotiationStatus status) {
		this.status= status;
	}
	public void addMessage(ChatMessage m) {
		messages.add(m);
	}
	public void addQuote(PriceQuote q) {
		quotes.add(q);
	}
	public PriceQuote getLatestQuote() {
	    if (quotes.isEmpty()) {
	        return null;
	    }
	    return quotes.get(quotes.size() - 1);
	}
	public void endWithoutDeal() {
	    if (status != NegotiationStatus.OPEN) {
	        throw new IllegalStateException("Only an open negotiation can be ended");
	    }
	    this.status = NegotiationStatus.ENDED_NO_DEAL;
	}
	public void agree() {
	    if (status != NegotiationStatus.OPEN) {
	        throw new IllegalStateException("Only an open negotiation can be agreed");
	    }
	    status = NegotiationStatus.AGREED;
	}

	
	

}
