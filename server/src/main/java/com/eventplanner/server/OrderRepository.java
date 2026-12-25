package com.eventplanner.server;

import java.sql.SQLException;
import java.util.List;

import com.eventplanner.common.entity.Order;
import com.eventplanner.common.entity.OrderStatus;
import com.eventplanner.common.entity.Payment;

import jakarta.persistence.EntityManager;

/**
 * Saves and loads orders in MySQL through the ORM: the order, its price quote and
 * its payments. findByStatus is used by OrderStatusScheduler.
 */
public class OrderRepository {

	private DatabaseConnection db() {
		return DatabaseConnection.getInstance();
	}

	/** Saves a new order (its quote must already be saved); afterwards o.getId() holds its new id. */
	public void create(Order o) throws SQLException {
		db().inTransaction(em -> {
			em.persist(o);
			return null;
		});
	}

	/** Saves a new payment of an order; afterwards p.getId() holds its new id. */
	public void addPayment(int orderId, Payment p) throws SQLException {
		db().inTransaction(em -> {
			findOrFail(em, orderId).addPayment(p);
			return null;
		});
	}

	/** Saves the order's status, close time, commission, cancel reason and cancellation fee. */
	public void update(Order o) throws SQLException {
		db().inTransaction(em -> {
			Order saved = findOrFail(em, o.getId());
			saved.setStatus(o.getStatus());
			saved.setClosedAt(o.getClosedAt());
			saved.setCommissionRate(o.getCommissionRate());
			saved.setCancelReason(o.getCancelReason());
			saved.setCancellationFee(o.getCancellationFee());
			return null;
		});
	}

	/** The order with its quote and payments, or null if it does not exist. */
	public Order findById(int id) throws SQLException {
		return db().read(em -> em.find(Order.class, id));
	}

	public List<Order> findByStatus(OrderStatus status) throws SQLException {
		return db().read(em -> em
				.createQuery("SELECT o FROM ServiceOrder o WHERE o.status = :status", Order.class)
				.setParameter("status", status)
				.getResultList());
	}

	private Order findOrFail(EntityManager em, int id) {
		Order o = em.find(Order.class, id);
		if (o == null) {
			throw new IllegalArgumentException("Order not found: " + id);
		}
		return o;
	}
}
