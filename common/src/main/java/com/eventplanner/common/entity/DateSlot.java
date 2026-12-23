package com.eventplanner.common.entity;

import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * A date and the hours in which ALL the selected vendors are available (PB-09, Req 4.14, 4.25).
 * Calculated during the check and not saved in the database.
 */

public class DateSlot implements Serializable {
    private static final long serialVersionUID = 1L;

    private LocalDate date;
    private LocalTime commonStart;
    private LocalTime commonEnd;

    public DateSlot() { }

    public DateSlot(LocalDate date, LocalTime commonStart, LocalTime commonEnd) {
        this.date = date;
        this.commonStart = commonStart;
        this.commonEnd = commonEnd;
    }

    public LocalDate getDate() { return date; }
    public LocalTime getCommonStart() { return commonStart; }
    public LocalTime getCommonEnd() { return commonEnd; }

    public int getDurationMinutes() {
        return (int) Duration.between(commonStart, commonEnd).toMinutes();
    }

    @Override
    public String toString() {
        return date + " " + commonStart + "-" + commonEnd + " (" + getDurationMinutes() + " min)";
    }
}