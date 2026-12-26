package com.eventplanner.common.protocol;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import com.eventplanner.common.entity.Guest;
import com.eventplanner.common.entity.GuestPage;
import com.eventplanner.common.entity.SeatingPlan;

/**
 * Payload of GUEST_MANAGEMENT (PB-22, PB-23): everything the customer's screen
 * shows - the guest page (null if it was not saved yet), the guests and the seating plan.
 */
public class GuestManagementData implements Serializable {

	private static final long serialVersionUID = 1L;
	private final GuestPage guestPage;
	private final ArrayList<Guest> guests;
	private final SeatingPlan seatingPlan;

	public GuestManagementData(GuestPage guestPage, List<Guest> guests, SeatingPlan seatingPlan) {
		this.guestPage = guestPage;
		this.guests = new ArrayList<>(guests);
		this.seatingPlan = seatingPlan;
	}

	public GuestPage getGuestPage() {
		return guestPage;
	}

	public List<Guest> getGuests() {
		return guests;
	}

	public SeatingPlan getSeatingPlan() {
		return seatingPlan;
	}

	@Override
	public String toString() {
		return "GuestManagementData [guestPage=" + guestPage + ", guests=" + guests.size() + ", seatingPlan="
				+ seatingPlan + "]";
	}
}
