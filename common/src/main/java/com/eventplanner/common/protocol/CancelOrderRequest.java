package com.eventplanner.common.protocol;

import java.io.Serializable;

import com.eventplanner.common.entity.CancelReason;

/**
 * Payload of CANCEL_ORDER: the order to cancel and the reason for the
 * cancellation (Req 6.19). VENDOR_BLOCKED means no cancellation fee (Req 6.17).
 */
public class CancelOrderRequest implements Serializable {
	private static final long serialVersionUID = 1L;
	private final int orderId;
	private final CancelReason reason;

	public CancelOrderRequest(int orderId, CancelReason reason) {
		this.orderId = orderId;
		this.reason = reason;
	}

	public int getOrderId() {
		return orderId;
	}

	public CancelReason getReason() {
		return reason;
	}

	@Override
	public String toString() {
		return "CancelOrderRequest [orderId=" + orderId + ", reason=" + reason + "]";
	}

}