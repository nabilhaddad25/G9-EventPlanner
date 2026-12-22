package com.eventplanner.common.entity;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * An order created when the customer accepts a price quote (SUC-11, SUC-13).
 * Handles closing with a deposit, deposit expiry (Req 6.8), cancellation fee
 * and refund (Req 6.9, 6.10, 6.17, 6.19) and the vendor's commission
 * (Req 2.18, 6.11).
 * Status: PENDING_DEPOSIT -> CLOSED -> DELIVERED / NOT_DELIVERED / CANCELLED,
 * or PENDING_DEPOSIT -> EXPIRED.
 */
public class Order implements Serializable {
	private static final long serialVersionUID = 1L;
	private int id;
	private OrderStatus status;
	private LocalDateTime closedAt;
	private double commissionRate;
	private CancelReason cancelReason;
	private double cancellationFee;
	private PriceQuote quote;
	private List<Payment> payments;
	private int vendorId;
	private int eventId;
	private int customerId;

	public Order(int id, PriceQuote quote, int vendorId, int eventId,int customerId) {
		this.id = id;
		this.status = OrderStatus.PENDING_DEPOSIT;
		this.closedAt = null;
		this.commissionRate = 0;
		this.cancelReason = null;
		this.cancellationFee = 0;
		this.quote = quote;
		this.payments = new ArrayList<>();
		this.vendorId = vendorId;
		this.eventId = eventId;
		this.customerId = customerId;
	}

	public int getId() {
		return id;
	}
	public OrderStatus getStatus() {
		return status;
	}
	public LocalDateTime getClosedAt() {
		return closedAt;
	}
	public double getCommissionRate() {
		return commissionRate;
	}
	public CancelReason getCancelReason() {
		return cancelReason;
	}
	public double getCancellationFee() {
		return cancellationFee;
	}
	public PriceQuote getQuote() {
		return quote;
	}
	public List<Payment> getPayments() {
		return payments;
	}
	public int getVendorId() {
		return vendorId;
	}
	public int getEventId() {
		return eventId;
	}
	public int getCustomerId() {
		return customerId;
	}
	public void setId(int id) {
		this.id=id;
	}
	public void setStatus(OrderStatus status) {
		this.status = status;
	}

	public void setClosedAt(LocalDateTime closedAt) {
		this.closedAt = closedAt;
	}

	public void setCommissionRate(double commissionRate) {
		this.commissionRate = commissionRate;
	}

	public void setCancelReason(CancelReason cancelReason) {
		this.cancelReason = cancelReason;
	}

	public void setCancellationFee(double cancellationFee) {
		this.cancellationFee = cancellationFee;
	}
	public void close(double commissionRate) {
	    if (status != OrderStatus.PENDING_DEPOSIT) {
	        throw new IllegalStateException("Only an order waiting for deposit can be closed");
	    }
	    this.status = OrderStatus.CLOSED;
	    this.closedAt = LocalDateTime.now();
	    this.commissionRate = commissionRate;
	}
	public void expire() {
	    if (status != OrderStatus.PENDING_DEPOSIT) {
	        throw new IllegalStateException("Only an order waiting for deposit can expire");
	    }
	    if (!quote.requiresDeposit()) {
	        throw new IllegalStateException("An order without a deposit cannot expire");
	    }
	    if (!LocalDate.now().isAfter(quote.getDepositDeadline())) {
	        throw new IllegalStateException("The deposit deadline has not passed yet");
	    }
	    this.status = OrderStatus.EXPIRED;
	}
	public void markDelivered() {
		if(status!=OrderStatus.CLOSED) {
			throw new IllegalStateException("Only a closed order can be marked delivered");
		}
		this.status=OrderStatus.DELIVERED;		
	}
	public void markNotDelivered() {
		if(status!=OrderStatus.CLOSED) {
			throw new IllegalStateException("Only a closed order can be marked not delivered");
		}
		this.status=OrderStatus.NOT_DELIVERED;			
	}
	public boolean isFutureService() {
		return quote.getServiceDate().isAfter(LocalDate.now());
	}
	public double getCommissionAmount() {
		if(status==OrderStatus.CLOSED || status==OrderStatus.DELIVERED) {
			return quote.getFinalPrice() * commissionRate / 100;		
		}
		return 0;
	}
	public void addPayment(Payment p) {
		payments.add(p);
	}
	public double getDepositPaid() {
	    double total = 0;
	    for (Payment p : payments) {
	        if (!p.isRefund()) {
	            total += p.getAmount();
	        }
	    }
	    return total;
	}
	public double calculateRefund() {
	    return getDepositPaid() - cancellationFee;
	}
	public double cancel(CancelReason reason) {
	    if (status != OrderStatus.CLOSED) {
	        throw new IllegalStateException("Only a closed order can be cancelled");
	    }
	    if (!isFutureService()) {
	        throw new IllegalStateException("The service date has already passed");
	    }
	    this.cancelReason = reason;
	    if (reason == CancelReason.VENDOR_BLOCKED) {
	        this.cancellationFee = 0;
	    } else {
	        int daysLeft = (int) ChronoUnit.DAYS.between(LocalDate.now(), quote.getServiceDate());
	        this.cancellationFee = quote.getCancellationPolicy().calculateFee(quote.getFinalPrice(), daysLeft);
	    }
	    this.status = OrderStatus.CANCELLED;
	    return calculateRefund();
	}
	public boolean isDepositOverdue() {
		if(status==OrderStatus.PENDING_DEPOSIT) {
			if(quote.requiresDeposit()) {
				if(quote.getDepositDeadline()!=null) {
					if(LocalDate.now().isAfter(quote.getDepositDeadline())) {
						return true;
					}
				}
			}
		}
		return false;
	}
}
