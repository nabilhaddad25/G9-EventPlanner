package com.eventplanner.server;

import java.sql.SQLException;

import com.eventplanner.common.entity.ChatMessage;
import com.eventplanner.common.entity.Negotiation;
import com.eventplanner.common.entity.NegotiationStatus;
import com.eventplanner.common.entity.PriceQuote;

import jakarta.persistence.EntityManager;

/**
 * Saves and loads negotiations in MySQL through the ORM. Saving a negotiation also
 * saves its chat messages and price quotes (cascade), and a quote's cancellation terms.
 */
public class NegotiationRepository {

	private DatabaseConnection db() {
		return DatabaseConnection.getInstance();
	}

	/** Saves a new negotiation; afterwards n.getId() holds its new id. */
	public void create(Negotiation n) throws SQLException {
		db().inTransaction(em -> {
			em.persist(n);
			return null;
		});
	}

	/** The negotiation with its messages and quotes, or null if it does not exist. */
	public Negotiation findById(int id) throws SQLException {
		return db().read(em -> em.find(Negotiation.class, id));
	}

	/** Saves a new chat message of a negotiation; afterwards m.getId() holds its new id. */
	public void addMessage(int negotiationId, ChatMessage m) throws SQLException {
		db().inTransaction(em -> {
			findOrFail(em, negotiationId).addMessage(m);
			return null;
		});
	}

	/** Saves a new price quote (and its cancellation terms); afterwards q.getId() holds its new id. */
	public void addQuote(int negotiationId, PriceQuote q) throws SQLException {
		db().inTransaction(em -> {
			findOrFail(em, negotiationId).addQuote(q);
			return null;
		});
	}

	public void updateStatus(int id, NegotiationStatus status) throws SQLException {
		db().inTransaction(em -> {
			findOrFail(em, id).setStatus(status);
			return null;
		});
	}

	private Negotiation findOrFail(EntityManager em, int id) {
		Negotiation n = em.find(Negotiation.class, id);
		if (n == null) {
			throw new IllegalArgumentException("Negotiation not found: " + id);
		}
		return n;
	}
}
