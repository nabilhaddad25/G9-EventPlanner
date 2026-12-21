package com.eventplanner.common.protocol;

import java.io.Serializable;

/**
 * Payload of CLOSE_ORDER: the order to close and whether the customer
 * pays the deposit now (a simulated payment, Req 6.18).
 */

public class CloseOrderRequest implements Serializable {
	private static final long serialVersionUID = 1L;
	private final int orderId;
	private final boolean payDeposit;

	public CloseOrderRequest(int orderId, boolean payDeposit) {
		this.orderId = orderId;
		this.payDeposit = payDeposit;
	}

	public int getOrderId() {
		return orderId;
	}

	public boolean getPayDeposit() {
		return payDeposit;
	}

	@Override
	public String toString() {
		return "CloseOrderRequest [orderId=" + orderId + ", payDeposit=" + payDeposit + "]";
	}

}
