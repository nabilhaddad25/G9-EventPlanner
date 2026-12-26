package com.eventplanner.server;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.eventplanner.common.entity.Guest;
import com.eventplanner.common.entity.GuestPage;
import com.eventplanner.common.entity.RsvpStatus;
import com.eventplanner.common.entity.SeatingPlan;
import com.eventplanner.common.entity.Table;

/**
 * Driver for GuestController and GuestManagementController (PB-22, PB-23). It runs
 * without MySQL: StubGuestRepository keeps the data of one event in memory.
 * To run: right click -> Run As -> Java Application.
 */
public class GuestControllerTest {
	private static final int EVENT = 5;

	/** Stub: answers like GuestRepository, but from lists in memory. */
	private static class StubGuestRepository extends GuestRepository {
		private GuestPage page;
		private boolean published;
		private int nextId = 1;
		private final List<Guest> guests = new ArrayList<>();
		private final List<Table> tables = new ArrayList<>();
		private final Map<Integer, Integer> tableOfGuest = new HashMap<>();

		@Override
		public GuestPage findPage(int eventId) {
			return page;
		}

		@Override
		public void savePage(GuestPage newPage) {
			page = newPage;
		}

		@Override
		public void publishSeating(int eventId) {
			published = true;
		}

		@Override
		public List<Guest> findGuests(int eventId) {
			return new ArrayList<>(guests);
		}

		@Override
		public Guest findGuestById(int guestId) {
			for (Guest guest : guests) {
				if (guest.getId() == guestId) {
					return guest;
				}
			}
			return null;
		}

		@Override
		public Guest findGuestByLinkAndPhone(String link, String phone) {
			for (Guest guest : guests) {
				if (page != null && page.getLink().equals(link) && guest.getPhone().equals(phone)) {
					return guest;
				}
			}
			return null;
		}

		@Override
		public void addGuest(Guest guest) {
			guest.setId(nextId++);
			guests.add(guest);
		}

		@Override
		public void removeGuest(int guestId) {
			guests.remove(findGuestById(guestId));
			tableOfGuest.remove(guestId);
		}

		@Override
		public void updateRsvp(Guest guest) {
			// the stub returns the saved object itself, so the change is already there
		}

		@Override
		public SeatingPlan findSeatingPlan(int eventId) {
			SeatingPlan plan = new SeatingPlan(eventId);
			plan.setGuests(guests);
			for (Table table : tables) {
				plan.addTable(table);
			}
			for (Guest guest : guests) {
				if (tableOfGuest.containsKey(guest.getId())) {
					plan.seat(guest, plan.getTable(tableOfGuest.get(guest.getId())));
				}
			}
			if (published && !tableOfGuest.isEmpty()) {
				plan.publish(); // publish() refuses an empty plan
			}
			return plan;
		}

		@Override
		public void addTable(int eventId, Table table) {
			tables.add(table);
		}

		@Override
		public void removeTable(int eventId, int tableNumber) {
			tables.removeIf(table -> table.getNumber() == tableNumber);
			tableOfGuest.values().removeIf(number -> number == tableNumber);
		}

		@Override
		public void updateGuestTable(int guestId, Table table) {
			if (table == null) {
				tableOfGuest.remove(guestId);
			} else {
				tableOfGuest.put(guestId, table.getNumber());
			}
		}
	}

	private static int passed = 0;
	private static int failed = 0;

	private static void check(String name, boolean ok) {
		System.out.println((ok ? "PASS  " : "FAIL  ") + name);
		if (ok) {
			passed++;
		} else {
			failed++;
		}
	}

	private interface Action {
		void run() throws SQLException;
	}

	private static boolean refused(Action action) throws SQLException {
		try {
			action.run();
			return false;
		} catch (IllegalArgumentException | IllegalStateException e) {
			return true;
		}
	}

	public static void main(String[] args) throws SQLException {
		StubGuestRepository repo = new StubGuestRepository();
		GuestManagementController customer = new GuestManagementController(repo);
		GuestController guest = new GuestController(repo);

		// guest page (SUC-23)
		check("seating cannot be published without a guest page", refused(() -> customer.publishSeating(EVENT)));
		customer.saveGuestPage(new GuestPage(EVENT, null, "hello", true, true, true));
		String code = repo.page.getLink();
		check("the first save creates a code of 8 characters", code.length() == 8);
		customer.saveGuestPage(new GuestPage(EVENT, "OTHER", "hello again", false, true, true));
		check("saving again keeps the same code", repo.page.getLink().equals(code));

		// guest list (SUC-23)
		customer.addGuest(EVENT, "מיכל אברהם", "0521111111");
		customer.addGuest(EVENT, "יוסי כהן", "052-2222222");
		check("the phone is saved in one format", repo.guests.get(0).getPhone().equals("052-1111111"));
		check("the same phone is refused", refused(() -> customer.addGuest(EVENT, "דנה לוי", "052 111 1111")));
		check("an empty name is refused", refused(() -> customer.addGuest(EVENT, " ", "052-3333333")));
		check("a wrong phone is refused", refused(() -> customer.addGuest(EVENT, "דנה לוי", "123")));

		// entering with the code (SUC-25)
		check("the right code and phone find the guest", guest.findGuest(code.toLowerCase(), "0521111111").getId() == 1);
		check("a wrong code finds nobody", guest.findGuest("WRONG", "0521111111") == null);
		check("a phone that is not on the list finds nobody", guest.findGuest(code, "0529999999") == null);

		// RSVP (SUC-26)
		check("a guest can confirm with a companion", guest.submitRSVP(1, true, 1));
		check("the answer is saved", repo.guests.get(0).getRsvp() == RsvpStatus.ATTENDING
				&& repo.guests.get(0).getSeatsNeeded() == 2);
		check("a negative number of companions is refused", refused(() -> guest.submitRSVP(1, true, -1)));
		check("a guest who was removed cannot answer", !guest.submitRSVP(99, true, 0));

		// seating (SUC-24)
		customer.addTable(EVENT, 1, 4);
		customer.addTable(EVENT, 2, 3);
		check("a table number cannot be used twice", refused(() -> customer.addTable(EVENT, 1, 10)));
		check("a table needs at least one seat", refused(() -> customer.addTable(EVENT, 3, 0)));
		check("a guest who did not answer cannot be seated", refused(() -> customer.assignSeat(EVENT, 2, 1)));
		customer.assignSeat(EVENT, 1, 1);
		guest.submitRSVP(2, true, 2);
		check("3 people do not fit in 2 free seats", refused(() -> customer.assignSeat(EVENT, 2, 1)));
		customer.assignSeat(EVENT, 2, 2);
		check("3 people fit exactly in 3 seats", repo.tableOfGuest.get(2) == 2);
		check("a guest of another event cannot be seated", refused(() -> customer.assignSeat(6, 1, 1)));

		// publishing and seeing the table (SUC-24, SUC-27)
		check("the table is hidden before publishing", !guest.getSeatAssignment(1).contains("1"));
		customer.publishSeating(EVENT);
		check("the guest sees the table after publishing", guest.getSeatAssignment(1).equals("שולחן 1"));

		// a changed answer (SUC-26) changes the seating
		guest.submitRSVP(1, true, 3);
		check("4 people still fit at table 1", repo.tableOfGuest.get(1) == 1);
		guest.submitRSVP(2, true, 3);
		check("a guest who no longer fits loses the table", !repo.tableOfGuest.containsKey(2));
		guest.submitRSVP(1, false, 3);
		check("a guest who declines loses the table and the companions",
				!repo.tableOfGuest.containsKey(1) && repo.guests.get(0).getCompanions() == 0);

		// companions are not allowed
		customer.saveGuestPage(new GuestPage(EVENT, null, "", true, true, false));
		check("companions are refused when the customer does not allow them",
				refused(() -> guest.submitRSVP(1, true, 1)));
		check("the guest alone can still confirm", guest.submitRSVP(1, true, 0));

		// removing a table
		customer.assignSeat(EVENT, 1, 1);
		customer.removeTable(EVENT, 1);
		check("the guests of a deleted table stay in the list", repo.guests.size() == 2 && repo.tableOfGuest.isEmpty());

		System.out.println(passed + " passed, " + failed + " failed");
		if (failed > 0) {
			System.exit(1);
		}
	}
}
