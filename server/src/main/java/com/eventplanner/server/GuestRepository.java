package com.eventplanner.server;

import java.sql.SQLException;
import java.util.List;

import com.eventplanner.common.entity.Guest;
import com.eventplanner.common.entity.GuestPage;
import com.eventplanner.common.entity.SeatingPlan;
import com.eventplanner.common.entity.Table;
import com.eventplanner.common.protocol.GuestEventDetails;

import jakarta.persistence.EntityManager;

/**
 * Saves and loads the guest pages, the guests and the seating of events in MySQL
 * through the ORM (PB-22, PB-23). Saving a seating plan also saves its tables and
 * which guest sits where. The tables are created by docs/guests.sql.
 */
public class GuestRepository {

	private DatabaseConnection db() {
		return DatabaseConnection.getInstance();
	}

	// ---------------------------------------------------------------- guest page

	/** Returns the guest page of the event, or null if it was not saved yet. */
	public GuestPage findPage(int eventId) throws SQLException {
		return db().read(em -> em.find(GuestPage.class, eventId));
	}

	/** Creates the event's page, or updates its settings if it exists. */
	public void savePage(GuestPage page) throws SQLException {
		db().inTransaction(em -> {
			GuestPage saved = em.find(GuestPage.class, page.getEventId());
			if (saved == null) {
				em.persist(page);
			} else {
				saved.updateSettings(page);
			}
			return null;
		});
	}

	// ---------------------------------------------------------------- guests

	public List<Guest> findGuests(int eventId) throws SQLException {
		return db().read(em -> guestsOf(em, eventId));
	}

	private List<Guest> guestsOf(EntityManager em, int eventId) {
		return em.createQuery("SELECT g FROM Guest g WHERE g.eventId = :eventId ORDER BY g.name", Guest.class)
				.setParameter("eventId", eventId)
				.getResultList();
	}

	/** Returns the guest, or null if there is none with this id. */
	public Guest findGuestById(int guestId) throws SQLException {
		return db().read(em -> em.find(Guest.class, guestId));
	}

	/** Returns the guest who has this phone in the event with this code, or null. */
	public Guest findGuestByLinkAndPhone(String link, String phone) throws SQLException {
		return db().read(em -> {
			List<Guest> found = em
					.createQuery("SELECT g FROM Guest g, GuestPage p WHERE p.eventId = g.eventId "
							+ "AND p.linkToken = :link AND g.phone = :phone", Guest.class)
					.setParameter("link", link)
					.setParameter("phone", phone)
					.getResultList();
			return found.isEmpty() ? null : found.get(0);
		});
	}

	/** Saves a new guest; afterwards guest.getId() holds the new id. */
	public void addGuest(Guest guest) throws SQLException {
		db().inTransaction(em -> {
			em.persist(guest);
			return null;
		});
	}

	/** Deletes the guest, and first takes the guest off the table. */
	public void removeGuest(int guestId) throws SQLException {
		db().inTransaction(em -> {
			Guest guest = findOrFail(em, guestId);
			SeatingPlan plan = em.find(SeatingPlan.class, guest.getEventId());
			if (plan != null) {
				plan.remove(guest);
				em.flush(); // the seat must be deleted before the guest it points to
			}
			em.remove(guest);
			return null;
		});
	}

	/** Saves the guest's answer and number of companions. */
	public void updateRsvp(Guest guest) throws SQLException {
		db().inTransaction(em -> {
			Guest saved = findOrFail(em, guest.getId());
			saved.setRsvp(guest.getRsvp());
			saved.setCompanions(guest.getCompanions());
			return null;
		});
	}

	private Guest findOrFail(EntityManager em, int guestId) {
		Guest guest = em.find(Guest.class, guestId);
		if (guest == null) {
			throw new IllegalArgumentException("Guest not found: " + guestId);
		}
		return guest;
	}

	// ---------------------------------------------------------------- seating

	/** The seating plan of the event with its guests; an empty plan if nothing was saved yet. */
	public SeatingPlan findSeatingPlan(int eventId) throws SQLException {
		return db().read(em -> {
			SeatingPlan plan = em.find(SeatingPlan.class, eventId);
			if (plan == null) {
				plan = new SeatingPlan(eventId);
			}
			plan.setGuests(guestsOf(em, eventId));
			return plan;
		});
	}

	public void addTable(int eventId, Table table) throws SQLException {
		db().inTransaction(em -> {
			findOrCreatePlan(em, eventId).addTable(table);
			return null;
		});
	}

	/** Deletes the table. The guests who sat there stay in the list, without a table. */
	public void removeTable(int eventId, int tableNumber) throws SQLException {
		db().inTransaction(em -> {
			findOrCreatePlan(em, eventId).removeTable(tableNumber);
			return null;
		});
	}

	/** Saves the guest's table; null means the guest has no table. */
	public void updateGuestTable(int guestId, Table table) throws SQLException {
		db().inTransaction(em -> {
			Guest guest = findOrFail(em, guestId);
			SeatingPlan plan = findOrCreatePlan(em, guest.getEventId());
			if (table == null) {
				plan.remove(guest);
			} else {
				plan.seat(guest, table);
			}
			return null;
		});
	}

	public void publishSeating(int eventId) throws SQLException {
		db().inTransaction(em -> {
			findOrCreatePlan(em, eventId).publish();
			return null;
		});
	}

	private SeatingPlan findOrCreatePlan(EntityManager em, int eventId) {
		SeatingPlan plan = em.find(SeatingPlan.class, eventId);
		if (plan == null) {
			plan = new SeatingPlan(eventId);
			em.persist(plan);
		}
		return plan;
	}

	// ---------------------------------------------------------------- event details

	/**
	 * What this guest may see about the event, or null if the event does not exist.
	 * This is the only method that reads the events table (PB-07).
	 */
	public GuestEventDetails findEventDetails(Guest guest, GuestPage page, String seat) throws SQLException {
		EventSummary event = db().read(em -> em.find(EventSummary.class, guest.getEventId()));
		if (event == null) {
			return null;
		}
		return new GuestEventDetails(event.getTitle(), event.getFromDate(), event.getToDate(),
				page.isShowTime() ? event.getStartTime() : null, page.isShowLocation() ? event.getLocation() : null,
				page.getWelcomeText(), page.isCompanionsAllowed(), guest, seat);
	}
}
