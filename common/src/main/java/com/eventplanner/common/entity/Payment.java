package com.eventplanner.common.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * A simulated payment of an order (Req 6.18): a deposit paid by the customer,
 * or a refund back to the customer when refund is true.
 */
public class Payment implements Serializable{

	private static final long serialVersionUID = 1L;
	private int id;
	private double amount;
	private boolean refund;
	private LocalDateTime paidAt;
	public Payment(int id, double amount, boolean refund, LocalDateTime paidAt) {
		this.id = id;
		this.amount = amount;
		this.refund = refund;
		this.paidAt = paidAt;
	}
	public int getId() {
		return id;
	}
	public void setId(int id) {
		this.id = id;
	}
	public double getAmount() {
		return amount;
	}
	public void setAmount(double amount) {
		this.amount = amount;
	}
	public boolean isRefund() {
		return refund;
	}
	public void setRefund(boolean refund) {
		this.refund = refund;
	}
	public LocalDateTime getPaidAt() {
		return paidAt;
	}
	public void setPaidAt(LocalDateTime paidAt) {
		this.paidAt = paidAt;
	}
	@Override
	public String toString() {
		return "Payment [id=" + id + ", amount=" + amount + ", refund=" + refund + ", paidAt=" + paidAt + "]";
	}

}

