package com.eventplanner.server;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * TEMPORARY, only until the Event entity exists (PB-07): the columns of the events
 * table that the guest page shows. It is only read, never saved. When Event is ready,
 * GuestRepository.findEventDetails uses it instead, and this class is deleted here
 * and in persistence.xml.
 */
@Entity
@Table(name = "events")
public class EventSummary {
	@Id
	private int id;

	private String title;

	@Column(name = "from_date")
	private LocalDate fromDate;

	@Column(name = "to_date")
	private LocalDate toDate;

	@Column(name = "start_time")
	private LocalTime startTime;

	private String location;

	/** Needed by the ORM. */
	protected EventSummary() {
	}

	public String getTitle() {
		return title;
	}

	public LocalDate getFromDate() {
		return fromDate;
	}

	public LocalDate getToDate() {
		return toDate;
	}

	public LocalTime getStartTime() {
		return startTime;
	}

	public String getLocation() {
		return location;
	}
}
