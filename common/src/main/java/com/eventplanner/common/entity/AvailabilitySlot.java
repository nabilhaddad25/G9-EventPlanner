package com.eventplanner.common.entity;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * One availability window of a vendor (date + hours), as in the class diagram.
 * Created for PB-09; Lin continues it in PB-06 (availability calendar).
 */
public class AvailabilitySlot implements Serializable {
    private static final long serialVersionUID = 1L;

    private int id;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private boolean bookedOutside;   // true = the vendor is booked outside the system

    public AvailabilitySlot() { }

    public AvailabilitySlot(int id, LocalDate date, LocalTime startTime, LocalTime endTime, boolean bookedOutside) {
        this.id = id;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.bookedOutside = bookedOutside;
    }

    public int getId() { return id; }
    public LocalDate getDate() { return date; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public boolean isBookedOutside() { return bookedOutside; }

    /** Same date and an overlap of positive length (touching hours do not count - Req 4.25). */
    public boolean overlaps(AvailabilitySlot other) {
        return date.equals(other.date)
                && startTime.isBefore(other.endTime)
                && other.startTime.isBefore(endTime);
    }

    /** True if this slot fully covers the given hours on the given date. */
    public boolean covers(LocalDate date, LocalTime from, LocalTime to) {
        return this.date.equals(date) && !startTime.isAfter(from) && !endTime.isBefore(to);
    }
}