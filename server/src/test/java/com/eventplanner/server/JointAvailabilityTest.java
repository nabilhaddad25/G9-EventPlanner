package com.eventplanner.server;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.eventplanner.common.entity.AvailabilitySlot;
import com.eventplanner.common.entity.DateSlot;

/** Simple checks for PB-09. Run as Java Application - every line should say PASS. */
public class JointAvailabilityTest {

    private static int passed = 0, failed = 0;

    public static void main(String[] args) {
        LocalDate d1 = LocalDate.of(2027, 3, 10);
        LocalDate d2 = LocalDate.of(2027, 3, 11);
        LocalDate d3 = LocalDate.of(2027, 3, 12);

        // 1. basic overlap: 10-18 and 14-22 -> 14-18
        List<DateSlot> r = run(vendor(slot(d1, 10, 18)), vendor(slot(d1, 14, 22)), null, null);
        check("1. basic overlap 14:00-18:00",
                r.size() == 1 && r.get(0).getCommonStart().equals(t(14)) && r.get(0).getCommonEnd().equals(t(18)));

        // 2. touching hours are not an overlap (Req 4.25): 13-19 and 19-23
        r = run(vendor(slot(d1, 13, 19)), vendor(slot(d1, 19, 23)), null, null);
        check("2. touching hours 13-19 / 19-23 -> no common date", r.isEmpty());

        // 3. a date without availability = not available (Req 4.24)
        r = run(vendor(slot(d1, 10, 20), slot(d2, 10, 20)), vendor(slot(d1, 12, 16)), null, null);
        check("3. vendor B has no slot on d2 -> only d1", r.size() == 1 && r.get(0).getDate().equals(d1));

        // 4. a slot booked outside the system does not count
        r = run(vendor(slot(d1, 10, 20)), vendor(booked(d1, 10, 20)), null, null);
        check("4. booked-outside slot is ignored", r.isEmpty());

        // 5. three vendors
        r = run3(vendor(slot(d1, 8, 20)), vendor(slot(d1, 12, 23)), vendor(slot(d1, 15, 18)));
        check("5. three vendors -> 15:00-18:00",
                r.size() == 1 && r.get(0).getCommonStart().equals(t(15)) && r.get(0).getCommonEnd().equals(t(18)));

        // 6. date range of the event
        r = run(vendor(slot(d1, 10, 20), slot(d3, 10, 20)), vendor(slot(d1, 10, 20), slot(d3, 10, 20)), d2, d3);
        check("6. range d2..d3 -> only d3", r.size() == 1 && r.get(0).getDate().equals(d3));

        // 7. no range (branch a) -> all common dates
        r = run(vendor(slot(d1, 10, 20), slot(d3, 10, 20)), vendor(slot(d1, 10, 20), slot(d3, 10, 20)), null, null);
        check("7. no range -> d1 and d3", r.size() == 2);

        // 8. two separate windows on the same day
        r = run(vendor(slot(d1, 8, 12), slot(d1, 16, 22)), vendor(slot(d1, 10, 18)), null, null);
        check("8. two windows -> 10-12 and 16-18", r.size() == 2
                && r.get(0).getCommonEnd().equals(t(12)) && r.get(1).getCommonStart().equals(t(16)));

        // 9. less than two vendors (branch b)
        try {
            Map<Integer, List<AvailabilitySlot>> one = new LinkedHashMap<>();
            one.put(1, vendor(slot(d1, 10, 20)));
            JointAvailabilityCalculator.findJointSlots(one, null, null);
            check("9. one vendor -> exception", false);
        } catch (IllegalArgumentException e) {
            check("9. one vendor -> exception", true);
        }

        // 10. duration
        check("10. getDurationMinutes 14-18 = 240", new DateSlot(d1, t(14), t(18)).getDurationMinutes() == 240);

        System.out.println("\nPassed: " + passed + ", Failed: " + failed);
    }

    // ---- helpers ----
    private static int id = 1;
    private static LocalTime t(int hour) { return LocalTime.of(hour, 0); }
    private static AvailabilitySlot slot(LocalDate d, int from, int to) {
        return new AvailabilitySlot(id++, d, t(from), t(to), false);
    }
    private static AvailabilitySlot booked(LocalDate d, int from, int to) {
        return new AvailabilitySlot(id++, d, t(from), t(to), true);
    }
    private static List<AvailabilitySlot> vendor(AvailabilitySlot... slots) { return Arrays.asList(slots); }

    private static List<DateSlot> run(List<AvailabilitySlot> a, List<AvailabilitySlot> b, LocalDate from, LocalDate to) {
        Map<Integer, List<AvailabilitySlot>> m = new LinkedHashMap<>();
        m.put(1, a);
        m.put(2, b);
        return JointAvailabilityCalculator.findJointSlots(m, from, to);
    }
    private static List<DateSlot> run3(List<AvailabilitySlot> a, List<AvailabilitySlot> b, List<AvailabilitySlot> c) {
        Map<Integer, List<AvailabilitySlot>> m = new LinkedHashMap<>();
        m.put(1, a);
        m.put(2, b);
        m.put(3, c);
        return JointAvailabilityCalculator.findJointSlots(m, null, null);
    }
    private static void check(String name, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
    }
}