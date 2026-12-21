package com.eventplanner.server;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import com.eventplanner.common.entity.CancelReason;
import com.eventplanner.common.entity.CancellationPolicy;
import com.eventplanner.common.entity.Order;
import com.eventplanner.common.entity.OrderStatus;
import com.eventplanner.common.entity.Payment;
import com.eventplanner.common.entity.PriceQuote;
import com.eventplanner.common.entity.ServiceType;

/**
 * Saves and loads orders in MySQL: the order, its price quote and its payments.
 * findByStatus is used by OrderStatusScheduler.
 */
public class OrderRepository {
	private Connection getConnection() throws SQLException {
		return DatabaseConnection.getInstance().getConnection();
	}

	public void create(Order o) throws SQLException {
		try (Connection conn = getConnection();
				PreparedStatement stmt = conn.prepareStatement(
						"INSERT INTO orders (quote_id, vendor_id, event_id, customer_id, status, commission_rate) "
								+ "VALUES (?, ?, ?, ?, ?, ?)",
						Statement.RETURN_GENERATED_KEYS)) {
			stmt.setInt(1, o.getQuote().getId());
			stmt.setInt(2, o.getVendorId());
			stmt.setInt(3, o.getEventId());
			stmt.setInt(4, o.getCustomerId());
			stmt.setString(5, o.getStatus().name());
			stmt.setDouble(6, o.getCommissionRate());
			stmt.executeUpdate();
			try (ResultSet keys = stmt.getGeneratedKeys()) {
				if (keys.next()) {
					o.setId(keys.getInt(1));
				}
			}

		}
	}

	public void addPayment(int orderId, Payment p) throws SQLException {
		try (Connection conn = getConnection();
				PreparedStatement stmt = conn.prepareStatement(
						"INSERT INTO payments (order_id, amount, refund) " + "Values (?,?,?)",
						Statement.RETURN_GENERATED_KEYS)) {
			stmt.setInt(1, orderId);
			stmt.setDouble(2, p.getAmount());
			stmt.setBoolean(3, p.isRefund());
			stmt.executeUpdate();
			try (ResultSet keys = stmt.getGeneratedKeys()) {
				if (keys.next()) {
					p.setId(keys.getInt(1));
				}
			}

		}
	}

	public void update(Order o) throws SQLException {
		try (Connection conn = getConnection();
				PreparedStatement stmt = conn
						.prepareStatement("UPDATE orders SET status = ?, closed_at = ?, commission_rate = ?, "
								+ "cancel_reason = ?, cancellation_fee = ? WHERE id = ?")) {
			stmt.setString(1, o.getStatus().name());

			if (o.getClosedAt() != null) {
				stmt.setTimestamp(2, Timestamp.valueOf(o.getClosedAt()));
			} else {
				stmt.setNull(2, Types.TIMESTAMP);
			}

			stmt.setDouble(3, o.getCommissionRate());

			if (o.getCancelReason() != null) {
				stmt.setString(4, o.getCancelReason().name());
			} else {
				stmt.setNull(4, Types.VARCHAR);
			}

			stmt.setDouble(5, o.getCancellationFee());
			stmt.setInt(6, o.getId());
			stmt.executeUpdate();
		}
	}
	public Order findById(int id) throws SQLException {
		try (Connection conn = getConnection();
				PreparedStatement stmt = conn.prepareStatement("SELECT * FROM orders WHERE id = ?")) {
			stmt.setInt(1, id);
			ResultSet rs = stmt.executeQuery();
			if (rs.next()) {
				PriceQuote quote = loadQuote(conn, rs.getInt("quote_id"));
				Order o = new Order(id, quote, rs.getInt("vendor_id"), rs.getInt("event_id"),
						rs.getInt("customer_id"));

				o.setStatus(OrderStatus.valueOf(rs.getString("status")));

				Timestamp closedAt = rs.getTimestamp("closed_at");
				if (closedAt != null) {
					o.setClosedAt(closedAt.toLocalDateTime());
				}

				o.setCommissionRate(rs.getDouble("commission_rate"));

				String cancelReason = rs.getString("cancel_reason");
				if (cancelReason != null) {
					o.setCancelReason(CancelReason.valueOf(cancelReason));
				}

				o.setCancellationFee(rs.getDouble("cancellation_fee"));

				loadPayments(conn, o);
				return o;
			}
		}
		return null;
	}

	private PriceQuote loadQuote(Connection conn, int quoteId) throws SQLException {
		try (PreparedStatement stmt = conn.prepareStatement("SELECT * FROM price_quotes WHERE id = ?")) {
			stmt.setInt(1, quoteId);
			ResultSet rs = stmt.executeQuery();
			if (rs.next()) {
				Date deadline = rs.getDate("deposit_deadline");
				LocalDate depositDeadline = (deadline != null) ? deadline.toLocalDate() : null;
				return new PriceQuote(quoteId, rs.getInt("version"),
						ServiceType.valueOf(rs.getString("service_type")), rs.getDate("service_date").toLocalDate(),
						rs.getTime("start_time").toLocalTime(), rs.getTime("end_time").toLocalTime(),
						rs.getDouble("price"), rs.getDouble("discount_percent"), rs.getDouble("deposit_amount"),
						depositDeadline, loadCancellationPolicy(conn, quoteId));
			}
		}
		return null;
	}

	private void loadPayments(Connection conn, Order o) throws SQLException {
		try (PreparedStatement stmt = conn
				.prepareStatement("SELECT * FROM payments WHERE order_id = ? ORDER BY paid_at, id")) {
			stmt.setInt(1, o.getId());
			ResultSet rs = stmt.executeQuery();
			while (rs.next()) {
				Payment p = new Payment(rs.getInt("id"), rs.getDouble("amount"), rs.getBoolean("refund"),
						rs.getTimestamp("paid_at").toLocalDateTime());
				o.addPayment(p);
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

	public List<Order> findByStatus(OrderStatus status) throws SQLException {
		List<Order> result = new ArrayList<>();
		try (Connection conn = getConnection();
				PreparedStatement stmt = conn.prepareStatement("SELECT id FROM orders WHERE status = ?")) {
			stmt.setString(1, status.name());
			ResultSet rs = stmt.executeQuery();
			while (rs.next()) {
				result.add(findById(rs.getInt("id")));
			}
		}
		return result;
	}
}
