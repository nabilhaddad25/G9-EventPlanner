package com.eventplanner.server;

import java.security.SecureRandom;
import java.sql.SQLException;

import com.eventplanner.common.entity.Guest;
import com.eventplanner.common.entity.GuestPage;
import com.eventplanner.common.entity.RsvpStatus;
import com.eventplanner.common.entity.SeatingPlan;
import com.eventplanner.common.entity.Table;
import com.eventplanner.common.protocol.GuestManagementData;
import com.eventplanner.common.validation.ContactValidator;

/**
 * Server logic of the customer's side: the guest page and the guest list (SUC-23)
 * and the seating plan (SUC-24). Invalid input throws IllegalArgumentException
 * with the text to show the user.
 */
public class GuestManagementController {
	// without letters and digits that look alike: O and 0, I and 1
	private static final String CODE_CHARACTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
	private static final int CODE_LENGTH = 8;
	private static final int MAX_TEXT_LENGTH = 300;
	private static final int MAX_TABLE_SEATS = 50;

	private final GuestRepository guestRepo;
	private final SecureRandom random = new SecureRandom();

	public GuestManagementController() {
		this(new GuestRepository());
	}

	/** Lets a test pass a stub repository instead of the real database. */
	public GuestManagementController(GuestRepository guestRepo) {
		this.guestRepo = guestRepo;
	}

	public GuestManagementData getData(int eventId) throws SQLException {
		return new GuestManagementData(guestRepo.findPage(eventId), guestRepo.findGuests(eventId),
				guestRepo.findSeatingPlan(eventId));
	}

	// ---------------------------------------------------------------- guest page and guests

	/** Saves the settings. The first save also creates the code that the customer shares. */
	public void saveGuestPage(GuestPage page) throws SQLException {
		if (page.getWelcomeText().length() > MAX_TEXT_LENGTH) {
			throw new IllegalArgumentException("הטקסט ארוך מדי (עד " + MAX_TEXT_LENGTH + " תווים)");
		}
		GuestPage saved = guestRepo.findPage(page.getEventId());
		page.setLinkToken(saved == null ? createCode() : saved.getLink());
		guestRepo.savePage(page);
	}

	private String createCode() {
		StringBuilder code = new StringBuilder();
		for (int i = 0; i < CODE_LENGTH; i++) {
			code.append(CODE_CHARACTERS.charAt(random.nextInt(CODE_CHARACTERS.length())));
		}
		return code.toString();
	}

	public void addGuest(int eventId, String name, String phone) throws SQLException {
		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException("צריך לכתוב את שם המוזמן");
		}
		String error = ContactValidator.validateContactName(name);
		if (error == null) {
			error = ContactValidator.validatePhone(phone);
		}
		if (error != null) {
			throw new IllegalArgumentException(error);
		}
		String normalPhone = ContactValidator.normalizePhone(phone);
		for (Guest guest : guestRepo.findGuests(eventId)) {
			if (guest.getPhone().equals(normalPhone)) {
				throw new IllegalArgumentException("הטלפון כבר רשום אצל " + guest.getName());
			}
		}
		guestRepo.addGuest(new Guest(0, eventId, name.strip(), normalPhone, RsvpStatus.PENDING, 0));
	}

	public void removeGuest(int eventId, int guestId) throws SQLException {
		guestRepo.removeGuest(findGuest(eventId, guestId).getId());
	}

	/** The guest must belong to the event, so one event can never change another event's guests. */
	private Guest findGuest(int eventId, int guestId) throws SQLException {
		Guest guest = guestRepo.findGuestById(guestId);
		if (guest == null || guest.getEventId() != eventId) {
			throw new IllegalArgumentException("המוזמן לא נמצא ברשימה");
		}
		return guest;
	}

	// ---------------------------------------------------------------- seating plan

	public void addTable(int eventId, int number, int seats) throws SQLException {
		if (number < 1) {
			throw new IllegalArgumentException("מספר השולחן צריך להיות 1 ומעלה");
		}
		if (seats < 1 || seats > MAX_TABLE_SEATS) {
			throw new IllegalArgumentException("מספר המקומות צריך להיות בין 1 ל-" + MAX_TABLE_SEATS);
		}
		Table table = new Table(number, seats, 0, 0);
		guestRepo.findSeatingPlan(eventId).addTable(table); // refuses a number that is already used
		guestRepo.addTable(eventId, table);
	}

	public void removeTable(int eventId, int number) throws SQLException {
		guestRepo.removeTable(eventId, number);
	}

	/** Seats the guest at the table; tableNumber 0 takes the guest off the table. */
	public void assignSeat(int eventId, int guestId, int tableNumber) throws SQLException {
		Guest guest = findGuest(eventId, guestId);
		if (tableNumber == 0) {
			guestRepo.updateGuestTable(guestId, null);
			return;
		}
		if (guest.getSeatsNeeded() == 0) {
			throw new IllegalArgumentException("אפשר לשבץ רק מוזמן שאישר הגעה");
		}
		SeatingPlan plan = guestRepo.findSeatingPlan(eventId);
		Table table = plan.getTable(tableNumber);
		if (table == null) {
			throw new IllegalArgumentException("השולחן לא נמצא");
		}
		if (!plan.assign(guest, table)) {
			throw new IllegalArgumentException("אין מספיק מקום בשולחן " + tableNumber + ": צריך "
					+ guest.getSeatsNeeded() + " מקומות");
		}
		guestRepo.updateGuestTable(guestId, table);
	}

	/** After this every guest sees the table in the guest page. */
	public void publishSeating(int eventId) throws SQLException {
		if (guestRepo.findPage(eventId) == null) {
			throw new IllegalArgumentException("קודם צריך לשמור את דף המוזמנים");
		}
		guestRepo.findSeatingPlan(eventId).publish(); // refuses a plan without seated guests
		guestRepo.publishSeating(eventId);
	}
}
