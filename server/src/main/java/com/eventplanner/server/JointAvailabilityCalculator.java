package com.eventplanner.server;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import com.eventplanner.common.entity.AvailabilitySlot;
import com.eventplanner.common.entity.DateSlot;

/**
 * PB-09 - joint availability check (SUC-8).
 * Pure calculation, no database: EventController.checkJointAvailability will
 * load the slots of each vendor and call findJointSlots.
 */
public final class JointAvailabilityCalculator {

    private JointAvailabilityCalculator() { }

    /**
     * @param slotsByVendor vendorId -> the availability slots of that vendor
     * @param from first date of the event range, or null (branch a: use all dates)
     * @param to   last date of the event range, or null
     * @return the dates and hours in which all vendors are available (empty = no common date)
     */
    public static List<DateSlot> findJointSlots(Map<Integer, List<AvailabilitySlot>> slotsByVendor,
                                                LocalDate from, LocalDate to) {
        if (slotsByVendor == null || slotsByVendor.size() < 2) {
            // branch b: at least two vendors are needed
            throw new IllegalArgumentException("At least two vendors are required");
        }

        List<List<AvailabilitySlot>> vendors = new ArrayList<>(slotsByVendor.values());
        List<DateSlot> result = new ArrayList<>();

        // a common date must be a date of the first vendor (Req 4.24: no slot = not available)
        TreeSet<LocalDate> candidateDates = new TreeSet<>();
        for (AvailabilitySlot s : vendors.get(0)) {
            if (!s.isBookedOutside() && inRange(s.getDate(), from, to)) {
                candidateDates.add(s.getDate());
            }
        }

        for (LocalDate date : candidateDates) {
            List<LocalTime[]> common = freeIntervals(vendors.get(0), date);

            for (int i = 1; i < vendors.size() && !common.isEmpty(); i++) {
                List<LocalTime[]> next = new ArrayList<>();
                for (LocalTime[] a : common) {
                    for (LocalTime[] b : freeIntervals(vendors.get(i), date)) {
                        LocalTime start = a[0].isAfter(b[0]) ? a[0] : b[0];
                        LocalTime end = a[1].isBefore(b[1]) ? a[1] : b[1];
                        if (start.isBefore(end)) {          // positive length only (Req 4.25)
                            next.add(new LocalTime[] { start, end });
                        }
                    }
                }
                common = next;
            }

            for (LocalTime[] interval : common) {
                result.add(new DateSlot(date, interval[0], interval[1]));
            }
        }
        return result;
    }

    private static boolean inRange(LocalDate date, LocalDate from, LocalDate to) {
        return (from == null || !date.isBefore(from)) && (to == null || !date.isAfter(to));
    }

    /** The free hours of one vendor on one date, sorted and merged (booked-outside slots are skipped). */
    private static List<LocalTime[]> freeIntervals(List<AvailabilitySlot> slots, LocalDate date) {
        List<LocalTime[]> list = new ArrayList<>();
        for (AvailabilitySlot s : slots) {
            if (s.getDate().equals(date) && !s.isBookedOutside()) {
                list.add(new LocalTime[] { s.getStartTime(), s.getEndTime() });
            }
        }
        list.sort((x, y) -> x[0].compareTo(y[0]));

        List<LocalTime[]> merged = new ArrayList<>();
        for (LocalTime[] cur : list) {
            if (!merged.isEmpty() && !cur[0].isAfter(merged.get(merged.size() - 1)[1])) {
                LocalTime[] last = merged.get(merged.size() - 1);
                if (cur[1].isAfter(last[1])) last[1] = cur[1];
            } else {
                merged.add(new LocalTime[] { cur[0], cur[1] });
            }
        }
        return merged;
    }
}