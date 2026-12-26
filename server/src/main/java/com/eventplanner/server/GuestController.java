package com.eventplanner.server;

import java.sql.SQLException;
import java.util.Locale;

import com.eventplanner.common.entity.Guest;
import com.eventplanner.common.entity.GuestPage;
import com.eventplanner.common.entity.SeatingPlan;
import com.eventplanner.common.entity.Table;
import com.eventplanner.common.protocol.GuestEventDetails;
import com.eventplanner.common.validation.ContactValidator;

/**
 * Server logic of the guest's side: entering with the invitation code (SUC-25),
 * confirming or declining (SUC-26) and seeing the table (SUC-27).
 * Invalid input throws IllegalArgumentException with the text to show the user.
 */
public class GuestController {
	private final GuestRepository guestRepo;

	public GuestController() {
		this(new GuestRepository());
	}

	/** Lets a test pass a stub repository instead of the real database. */
	public GuestController(GuestRepository guestRepo) {
		this.guestRepo = guestRepo;
	}

	/** Returns the guest who has this code and phone, or null. */
	public Guest findGuest(String link, String phone) throws SQLException {
		if (link == null || phone == null) {
			return null;
		}
		return guestRepo.findGuestByLinkAndPhone(link.trim().toUpperCase(Locale.ROOT), ContactValidator.normalizePhone(phone));
	}

	/** Returns what the guest may see about the event, or null if the guest or the event was removed. */
	public GuestEventDetails getEventDetailsForGuest(int guestId) throws SQLException {
		Guest guest = guestRepo.findGuestById(guestId);
		if (guest == null) {
			return null;
		}
		GuestPage page = guestRepo.findPage(guest.getEventId());
		if (page == null) {
			return null;
		}
		return guestRepo.findEventDetails(guest, page, getSeatAssignment(guestId));
	}

	/** Returns false if the guest was removed from the list. */
	public boolean submitRSVP(int guestId, boolean attending, int companions) throws SQLException {
		Guest guest = guestRepo.findGuestById(guestId);
		if (guest == null) {
			return false;
		}
		GuestPage page = guestRepo.findPage(guest.getEventId());
		if (attending && companions > 0 && (page == null || !page.isCompanionsAllowed())) {
			throw new IllegalArgumentException("באירוע הזה אי אפשר להביא מלווים");
		}
		guest.respond(attending, companions);
		guestRepo.updateRsvp(guest);

		// the new answer may not fit the table: the guest does not come, or brings more people
		SeatingPlan plan = guestRepo.findSeatingPlan(guest.getEventId());
		Table table = plan.getTableOf(guest);
		if (table != null && (guest.getSeatsNeeded() == 0 || plan.getFreeSeats(table) < 0)) {
			guestRepo.updateGuestTable(guestId, null);
		}
		return true;
	}

	/** The text about the guest's table. The table is hidden until the customer publishes the seating. */
	public String getSeatAssignment(int guestId) throws SQLException {
		Guest guest = guestRepo.findGuestById(guestId);
		if (guest == null) {
			return "";
		}
		SeatingPlan plan = guestRepo.findSeatingPlan(guest.getEventId());
		if (!plan.isPublished()) {
			return "סידור הישיבה עדיין לא פורסם";
		}
		Table table = plan.getTableOf(guest);
		return table == null ? "עדיין לא נקבע לך שולחן" : "שולחן " + table.getNumber();
	}
}
