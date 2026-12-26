package com.eventplanner.common.entity;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.Transient;

/**
 * The seating plan of an event (SUC-24): which guest sits at which table.
 * A guest is seated only if the table has room for the guest and the companions.
 */
// the full name of the annotation, because Table in this package is a table with seats
@Entity
@jakarta.persistence.Table(name = "seating_plans")
public class SeatingPlan implements Serializable {

	private static final long serialVersionUID = 1L;

	// an event has one plan, so the event's id is also the plan's id
	@Id
	@Column(name = "event_id")
	private int eventId;

	private boolean published;

	// stored as rows of table seating_tables
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "seating_tables", joinColumns = @JoinColumn(name = "event_id"))
	@Fetch(FetchMode.SUBSELECT)
	private List<Table> tables = new ArrayList<>();

	// guest id -> table number, stored as rows of table seat_assignments
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "seat_assignments", joinColumns = @JoinColumn(name = "event_id"))
	@MapKeyColumn(name = "guest_id")
	@Column(name = "table_number")
	@Fetch(FetchMode.SUBSELECT)
	private Map<Integer, Integer> tableOfGuest = new HashMap<>();

	// the guests of the event, needed to count seats; they are saved in their own table (see Guest)
	@Transient
	private List<Guest> guests = new ArrayList<>();

	/** Needed by the ORM. */
	protected SeatingPlan() {
	}

	public SeatingPlan(int eventId) {
		this.eventId = eventId;
	}

	public void setGuests(List<Guest> guests) {
		this.guests = new ArrayList<>(guests);
	}

	// ---------------------------------------------------------------- tables

	public void addTable(Table table) {
		if (getTable(table.getNumber()) != null) {
			throw new IllegalArgumentException("כבר יש שולחן מספר " + table.getNumber());
		}
		tables.add(table);
	}

	/** Deletes the table. The guests who sat there have no table any more. */
	public void removeTable(int number) {
		tables.removeIf(table -> table.getNumber() == number);
		tableOfGuest.values().removeIf(tableNumber -> tableNumber == number);
	}

	/** Returns the table with this number, or null if there is none. */
	public Table getTable(int number) {
		for (Table table : tables) {
			if (table.getNumber() == number) {
				return table;
			}
		}
		return null;
	}

	/** The tables, ordered by number. */
	public List<Table> getTables() {
		List<Table> result = new ArrayList<>(tables);
		result.sort(Comparator.comparingInt(Table::getNumber));
		return result;
	}

	// ---------------------------------------------------------------- guests at the tables

	/**
	 * Seats the guest at the table (also moves a guest who already has a table).
	 * Returns false if the guest did not confirm or the table has no room.
	 */
	public boolean assign(Guest guest, Table table) {
		int seatsNeeded = guest.getSeatsNeeded();
		if (seatsNeeded == 0) {
			return false;
		}
		int free = getFreeSeats(table);
		if (getTableOf(guest) != null && getTableOf(guest).getNumber() == table.getNumber()) {
			free += seatsNeeded; // the guest's own seats do not count as taken
		}
		if (free < seatsNeeded) {
			return false;
		}
		seat(guest, table);
		return true;
	}

	/** Puts the guest at the table without checking if there is room. */
	public void seat(Guest guest, Table table) {
		tableOfGuest.put(guest.getId(), table.getNumber());
	}

	/** Takes the guest off the table; does nothing if the guest has no table. */
	public void remove(Guest guest) {
		tableOfGuest.remove(guest.getId());
	}

	/** Returns the guest's table, or null if the guest has no table yet. */
	public Table getTableOf(Guest guest) {
		Integer number = tableOfGuest.get(guest.getId());
		return number == null ? null : getTable(number);
	}

	public List<Guest> getGuestsAt(Table table) {
		List<Guest> result = new ArrayList<>();
		for (Guest guest : guests) {
			Integer number = tableOfGuest.get(guest.getId());
			if (number != null && number == table.getNumber()) {
				result.add(guest);
			}
		}
		return result;
	}

	/** Negative if more people sit at the table than it has seats. */
	public int getFreeSeats(Table table) {
		int free = table.getSeats();
		for (Guest guest : getGuestsAt(table)) {
			free -= guest.getSeatsNeeded();
		}
		return free;
	}

	// ---------------------------------------------------------------- publishing

	/** From now on every guest can see the table (SUC-27). */
	public void publish() {
		if (tableOfGuest.isEmpty()) {
			throw new IllegalStateException("עדיין אין מוזמנים ששובצו לשולחן");
		}
		published = true;
	}

	public boolean isPublished() {
		return published;
	}

	public int getEventId() {
		return eventId;
	}

	@Override
	public String toString() {
		return "SeatingPlan [eventId=" + eventId + ", published=" + published + ", tables=" + tables.size()
				+ ", seated=" + tableOfGuest + "]";
	}

	/** Before sending to the client: plain Java collections instead of Hibernate's own classes. */
	private void writeObject(ObjectOutputStream out) throws IOException {
		tables = new ArrayList<>(tables);
		tableOfGuest = new HashMap<>(tableOfGuest);
		out.defaultWriteObject();
	}
}
