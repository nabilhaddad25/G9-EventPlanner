package com.eventplanner.common.entity;

import java.io.Serializable;

import jakarta.persistence.Embeddable;

/**
 * A table in a venue sketch (PB-12) or in the seating plan of an event (PB-23):
 * its number, how many seats it has and where it stands.
 * It has no id of its own: it is saved as part of the plan (or sketch) that holds it.
 */
@Embeddable
public class Table implements Serializable {

	private static final long serialVersionUID = 1L;
	private int number;
	private int seats;
	private double x;
	private double y;

	/** Needed by the ORM. */
	protected Table() {
	}

	public Table(int number, int seats, double x, double y) {
		this.number = number;
		this.seats = seats;
		this.x = x;
		this.y = y;
	}

	public int getNumber() {
		return number;
	}

	public int getSeats() {
		return seats;
	}

	public double getX() {
		return x;
	}

	public double getY() {
		return y;
	}

	@Override
	public String toString() {
		return "Table [number=" + number + ", seats=" + seats + ", x=" + x + ", y=" + y + "]";
	}
}
