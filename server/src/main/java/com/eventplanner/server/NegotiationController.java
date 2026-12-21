package com.eventplanner.server;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.eventplanner.common.entity.ChatMessage;
import com.eventplanner.common.entity.Negotiation;
import com.eventplanner.common.entity.NegotiationStatus;
import com.eventplanner.common.entity.PriceQuote;

/**
 * Server logic of negotiations (SUC-10): start a negotiation, send chat messages,
 * submit quotes, and end a negotiation without a deal.
 */
public class NegotiationController {
	private NegotiationRepository repo = new NegotiationRepository();

	public int startNegotiation(int customerId, int vendorId, int eventId) throws SQLException {
		Negotiation n = new Negotiation(0, vendorId, eventId);
		repo.create(n);
		return n.getId();

	}

	public boolean sendChatMessage(int negotiationId, int senderId, String content) throws SQLException {
		if (content == null || content.isBlank()) {
			return false;
		}
		Negotiation n = repo.findById(negotiationId);
		if (n == null || n.getStatus() != NegotiationStatus.OPEN) {
			return false;
		}
		ChatMessage m = new ChatMessage(0, content, LocalDateTime.now(), senderId);
		repo.addMessage(negotiationId, m);
		return true;
	}

	public boolean submitQuote(int negotiationId, PriceQuote quote) throws SQLException {
		if (quote == null) {
			return false;
		}
		Negotiation n = repo.findById(negotiationId);
		if (n == null || n.getStatus() != NegotiationStatus.OPEN) {
			return false;
		}
		if (quote.getPrice() <= 0) {
			return false;
		}
		if (quote.getServiceDate().isBefore(LocalDate.now())) {
			return false;
		}
		if (!quote.getEndTime().isAfter(quote.getStartTime())) {
			return false;
		}
		quote.setVersion(n.getQuotes().size() + 1);
		repo.addQuote(negotiationId, quote);
		return true;
	}

	public boolean rejectQuoteOrEndNegotiation(int negotiationId) throws SQLException {
		Negotiation n = repo.findById(negotiationId);
		if (n == null || n.getStatus() != NegotiationStatus.OPEN) {
			return false;
		}
		n.endWithoutDeal();
		repo.updateStatus(negotiationId, n.getStatus());
		return true;
	}
}
