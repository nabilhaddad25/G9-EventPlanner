package com.eventplanner.server;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.eventplanner.common.entity.CancelReason;
import com.eventplanner.common.entity.Negotiation;
import com.eventplanner.common.entity.NegotiationStatus;
import com.eventplanner.common.entity.Order;
import com.eventplanner.common.entity.OrderStatus;
import com.eventplanner.common.entity.Payment;
import com.eventplanner.common.entity.PriceQuote;

/**
 * Server logic of orders (SUC-11, SUC-13): accept a quote, close an order with
 * a deposit, cancel an order, mark the service as provided or not, and expire
 * unpaid orders. Uses a fixed 5% commission until CommissionRule is ready.
 */
public class OrderController {
	private OrderRepository orderRepo = new OrderRepository();
	private NegotiationRepository negRepo = new NegotiationRepository();
	private static final double DEFAULT_COMMISSION_RATE = 5;

	public int acceptQuote(int negotiationId, int customerId) throws SQLException {
		Negotiation n = negRepo.findById(negotiationId);
		if (n == null || n.getStatus() != NegotiationStatus.OPEN) {
			return -1;
		}
		PriceQuote quote = n.getLatestQuote();
		if (quote == null) {
			return -1;
		}
		Order o = new Order(0, quote, n.getVendorId(), n.getEventId(), customerId);
		orderRepo.create(o);
		n.agree();
		negRepo.updateStatus(negotiationId, n.getStatus());
		return o.getId();
	}

	public boolean closeOrder(int orderId, boolean payDeposit) throws SQLException {
		Order o = orderRepo.findById(orderId);
		if (o == null || o.getStatus() != OrderStatus.PENDING_DEPOSIT) {
			return false;
		}
		PriceQuote quote = o.getQuote();
		if (quote.requiresDeposit()) {
			if (!payDeposit) {
				return false;
			}
			if (quote.getDepositDeadline() != null && LocalDate.now().isAfter(quote.getDepositDeadline())) {
				return false;
			}
			Payment p = new Payment(0, quote.getDepositAmount(), false, LocalDateTime.now());
			orderRepo.addPayment(orderId, p);
			o.addPayment(p);
		}
		o.close(DEFAULT_COMMISSION_RATE);
		orderRepo.update(o);
		return true;
	}

	public double cancelOrder(int orderId, CancelReason reason) throws SQLException {
		Order o = orderRepo.findById(orderId);
		if (o == null) {
			throw new IllegalArgumentException("Order not found:" + orderId);
		}
		double refund = o.cancel(reason);
		if (refund > 0) {
			Payment p = new Payment(0, refund, true, LocalDateTime.now());
			orderRepo.addPayment(orderId, p);
			o.addPayment(p);
		}
		if (refund < 0) {
			Payment p = new Payment(0, -refund, false, LocalDateTime.now());
			orderRepo.addPayment(orderId, p);
			o.addPayment(p);
		}
		orderRepo.update(o);
		return refund;
	}

	public boolean markServiceAsProvided(int orderId) throws SQLException {
		Order o = orderRepo.findById(orderId);
		if (o == null || o.getStatus() != OrderStatus.CLOSED) {
			return false;
		}
		o.markDelivered();
		orderRepo.update(o);
		return true;
	}

	public boolean reportServiceNotProvided(int orderId) throws SQLException {
		Order o = orderRepo.findById(orderId);
		if (o == null || o.getStatus() != OrderStatus.CLOSED) {
			return false;
		}
		o.markNotDelivered();
		orderRepo.update(o);
		return true;
	}
	public void expireUnpaidOrders() throws SQLException{
		for  (Order o: orderRepo.findByStatus(OrderStatus.PENDING_DEPOSIT)) {
			if(o.isDepositOverdue()) {
				o.expire();
				orderRepo.update(o);
			}
		}
	}
	
}
