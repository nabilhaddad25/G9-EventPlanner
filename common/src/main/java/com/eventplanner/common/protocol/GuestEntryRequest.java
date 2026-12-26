package com.eventplanner.common.protocol;

import java.io.Serializable;

/**
 * Request box for GET_GUEST_EVENT (PB-22): the code from the invitation and the
 * guest's phone, which together identify the guest.
 */
public class GuestEntryRequest implements Serializable {

	private static final long serialVersionUID = 1L;
	private final String link;
	private final String phone;

	public GuestEntryRequest(String link, String phone) {
		this.link = link;
		this.phone = phone;
	}

	public String getLink() {
		return link;
	}

	public String getPhone() {
		return phone;
	}

	@Override
	public String toString() {
		return "GuestEntryRequest [link=" + link + ", phone=" + phone + "]";
	}
}
