package com.eventplanner.server;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Types;
import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;

import com.eventplanner.common.entity.CancellationPolicy;
import com.eventplanner.common.entity.ChatMessage;
import com.eventplanner.common.entity.Negotiation;
import com.eventplanner.common.entity.NegotiationStatus;
import com.eventplanner.common.entity.PriceQuote;
import com.eventplanner.common.entity.ServiceType;

/**
 * Saves and loads negotiations in MySQL: the negotiation, its chat messages,
 * its price quotes and their cancellation terms.
 */
public class NegotiationRepository {
	private Connection getConnection() throws SQLException {
		return DatabaseConnection.getInstance().getConnection();
	}

	public void create(Negotiation n) throws SQLException {
		try (Connection conn = getConnection();
				PreparedStatement stmt = conn.prepareStatement(
						"INSERT INTO negotiations (vendor_id, event_id, status) VALUES (?, ?, ?)",
						Statement.RETURN_GENERATED_KEYS)) {
			stmt.setInt(1, n.getVendorId());
			stmt.setInt(2, n.getEventId());
			stmt.setString(3, n.getStatus().name());
			stmt.executeUpdate();

			try (ResultSet keys = stmt.getGeneratedKeys()) {
				if (keys.next()) {
					n.setId(keys.getInt(1));
				}
			}
		}
	}

	public Negotiation findById(int id) throws SQLException {
		try (Connection conn = getConnection();
				PreparedStatement stmt = conn.prepareStatement("SELECT * FROM negotiations WHERE id = ?")) {
			stmt.setInt(1, id);
			ResultSet rs = stmt.executeQuery();
			if (rs.next()) {
				int vendorId = rs.getInt("vendor_id");
				int eventId = rs.getInt("event_id");
				Negotiation n = new Negotiation(id, vendorId, eventId);
				n.setStatus(NegotiationStatus.valueOf(rs.getString("status")));
				loadMessages(conn, n);
				loadQuotes(conn, n);
				return n;
			}
		}
		return null;
	}

	private void loadMessages(Connection conn, Negotiation n) throws SQLException {
		try (PreparedStatement stmt = conn
				.prepareStatement("SELECT * FROM chat_messages WHERE negotiation_id = ? ORDER BY sent_at, id")) {
			stmt.setInt(1, n.getId());
			ResultSet rs = stmt.executeQuery();
			while (rs.next()) {
				ChatMessage m = new ChatMessage(rs.getInt("id"), rs.getString("content"),
						rs.getTimestamp("sent_at").toLocalDateTime(), rs.getInt("sender_id"));
				n.addMessage(m);
			}
		}
	}

	private void loadQuotes(Connection conn, Negotiation n) throws SQLException {
		try (PreparedStatement stmt = conn
				.prepareStatement("SELECT * FROM price_quotes WHERE negotiation_id = ? ORDER BY version")) {
			stmt.setInt(1, n.getId());
			ResultSet rs = stmt.executeQuery();
			while (rs.next()) {
				int quoteId = rs.getInt("id");
				Date deadline = rs.getDate("deposit_deadline");
				LocalDate depositDeadline = (deadline != null) ? deadline.toLocalDate() : null;
				PriceQuote q = new PriceQuote(quoteId, rs.getInt("version"),
						ServiceType.valueOf(rs.getString("service_type")), rs.getDate("service_date").toLocalDate(),
						rs.getTime("start_time").toLocalTime(), rs.getTime("end_time").toLocalTime(),
						rs.getDouble("price"), rs.getDouble("discount_percent"), rs.getDouble("deposit_amount"),
						depositDeadline, loadCancellationPolicy(conn, quoteId));
				n.addQuote(q);
			}
		}
	}

	private CancellationPolicy loadCancellationPolicy(Connection conn, int quoteId) throws SQLException {
		TreeMap<Integer, Double> fees = new TreeMap<>();
		try (PreparedStatement stmt = conn
				.prepareStatement("SELECT days_before, fee_percent FROM cancellation_terms WHERE quote_id = ?")) {
			stmt.setInt(1, quoteId);
			ResultSet rs = stmt.executeQuery();
			while (rs.next()) {
				fees.put(rs.getInt("days_before"), rs.getDouble("fee_percent"));
			}
		}
		return new CancellationPolicy(fees);
	}

	public void addMessage(int negotiationId, ChatMessage m) throws SQLException {
		try (Connection conn = getConnection();
				PreparedStatement stmt = conn.prepareStatement(
						"INSERT INTO chat_messages (negotiation_id, sender_id, content) VALUES (?, ?, ?)",
						Statement.RETURN_GENERATED_KEYS)) {
			stmt.setInt(1, negotiationId);
			stmt.setInt(2, m.getSenderId());
			stmt.setString(3, m.getContent());
			stmt.executeUpdate();

			try (ResultSet keys = stmt.getGeneratedKeys()) {
				if (keys.next()) {
					m.setId(keys.getInt(1));
				}
			}
		}

	}

	public void updateStatus(int id, NegotiationStatus status) throws SQLException {
		try (Connection conn = getConnection();
				PreparedStatement stmt = conn.prepareStatement("UPDATE negotiations SET status = ? WHERE id = ?")) {
			stmt.setString(1, status.name());
			stmt.setInt(2, id);
			stmt.executeUpdate();
		}
	}

	public void addQuote(int negotiationId, PriceQuote q) throws SQLException {
		try (Connection conn = getConnection()) {

			// Part 1: the quote itself
			try (PreparedStatement stmt = conn.prepareStatement(
					"INSERT INTO price_quotes (negotiation_id, version, service_type, service_date, start_time, end_time, "
							+ "price, discount_percent, deposit_amount, deposit_deadline) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
					Statement.RETURN_GENERATED_KEYS)) {
				stmt.setInt(1, negotiationId);
				stmt.setInt(2, q.getVersion());
				stmt.setString(3, q.getServiceType().name());
				stmt.setDate(4, Date.valueOf(q.getServiceDate()));
				stmt.setTime(5, Time.valueOf(q.getStartTime()));
				stmt.setTime(6, Time.valueOf(q.getEndTime()));
				stmt.setDouble(7, q.getPrice());
				stmt.setDouble(8, q.getDiscountPercent());
				stmt.setDouble(9, q.getDepositAmount());
				if (q.getDepositDeadline() != null) {
					stmt.setDate(10, Date.valueOf(q.getDepositDeadline()));
				} else {
					stmt.setNull(10, Types.DATE);
				}
				stmt.executeUpdate();

				try (ResultSet keys = stmt.getGeneratedKeys()) {
					if (keys.next()) {
						q.setId(keys.getInt(1));
					}
				}
			}

			// Part 2: one row per cancellation term
			if (q.getCancellationPolicy() != null) {
				try (PreparedStatement termStmt = conn.prepareStatement(
						"INSERT INTO cancellation_terms (quote_id, days_before, fee_percent) VALUES (?, ?, ?)")) {
					for (Map.Entry<Integer, Double> term : q.getCancellationPolicy().getFeeByDaysBefore().entrySet()) {
						termStmt.setInt(1, q.getId());
						termStmt.setInt(2, term.getKey());
						termStmt.setDouble(3, term.getValue());
						termStmt.executeUpdate();
					}
				}
			}
		}
	}

}
