package com.eventplanner.common.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A simulated payment of an order (Req 6.18): a deposit paid by the customer,
 * or a refund back to the customer when refund is true.
 */
@Entity
@Table(name = "payments")
public class Payment implements Serializable {

	private static final long serialVersionUID = 1L;
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private int id;

	private double amount;

	private boolean refund;

	@Column(name = "paid_at")
	private LocalDateTime paidAt;

	/** Needed by the ORM. */
	protected Payment() {
	}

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

