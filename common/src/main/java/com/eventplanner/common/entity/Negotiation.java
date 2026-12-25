package com.eventplanner.common.entity;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/**
 * A negotiation between a customer and a vendor about one event (SUC-10).
 * Holds the chat messages and every version of the price quote.
 * Status: OPEN -> AGREED (quote accepted) or ENDED_NO_DEAL.
 */
@Entity
@Table(name = "negotiations")
public class Negotiation implements Serializable {

	private static final long serialVersionUID = 1L;
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private int id;

	@Enumerated(EnumType.STRING)
	private NegotiationStatus status;

	@Column(name = "vendor_id")
	private int vendorId;

	@Column(name = "event_id")
	private int eventId;

	// table chat_messages, column negotiation_id
	@OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
	@JoinColumn(name = "negotiation_id", nullable = false)
	@OrderBy("sentAt ASC, id ASC")
	@Fetch(FetchMode.SUBSELECT)
	private List<ChatMessage> messages;

	// table price_quotes, column negotiation_id
	@OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
	@JoinColumn(name = "negotiation_id", nullable = false)
	@OrderBy("version ASC")
	@Fetch(FetchMode.SUBSELECT)
	private List<PriceQuote> quotes;

	/** Needed by the ORM (Hibernate creates the object, then fills the fields). */
	protected Negotiation() {
	}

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

	
	


	/**
	 * Before the negotiation is sent to the client, replace Hibernate's own list
	 * classes with plain ArrayLists, because the client does not have Hibernate.
	 */
	private void writeObject(ObjectOutputStream out) throws IOException {
		messages = new ArrayList<>(messages);
		quotes = new ArrayList<>(quotes);
		out.defaultWriteObject();
	}
}
