package com.eventplanner.server;

import java.util.ArrayList;
import java.util.List;

import com.eventplanner.common.entity.ContactDetails;
import com.eventplanner.common.entity.ServiceType;
import com.eventplanner.common.entity.Vendor;
import com.eventplanner.common.entity.VendorStatus;

/** Tests for PB-01 - based on the acceptance tests in assignment 1 (part 3.2). */
public class VendorCatalogSearchTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        ContactDetails c = new ContactDetails("contact", "050-0000000", "a@b.com", "address");

        Vendor alon  = new Vendor(10, "DJ Alon", List.of(ServiceType.DJ), "Haifa", VendorStatus.APPROVED, true, 4.8, c);
        Vendor roei  = new Vendor(11, "DJ Roei", List.of(ServiceType.DJ), "Haifa", VendorStatus.APPROVED, false, 4.5, c);
        Vendor gil   = new Vendor(12, "DJ Gil", List.of(ServiceType.DJ), "Haifa", VendorStatus.PENDING_APPROVAL, false, 0, c);
        Vendor flash = new Vendor(20, "Flash Photo", List.of(ServiceType.PHOTOGRAPHER), "Tel Aviv", VendorStatus.APPROVED, true, 4.7, c);
        Vendor or    = new Vendor(21, "Or Photo", List.of(ServiceType.PHOTOGRAPHER), "Haifa", VendorStatus.APPROVED, false, 4.2, c);
        Vendor bad   = new Vendor(30, "DJ Blocked", List.of(ServiceType.DJ), "Haifa", VendorStatus.BLOCKED, false, 1.0, c);

        // regular vendor 11 is before sponsored 10 in the list - to check the order
        List<Vendor> all = new ArrayList<>(List.of(roei, alon, gil, flash, or, bad));

        // Test 1 (acceptance test 1): DJ in Haifa -> 10 and 11, 10 first, 12 (pending) not shown
        List<Vendor> r = VendorCatalogSearch.search(all, ServiceType.DJ, "Haifa", null);
        check("1. DJ + Haifa -> [10, 11]", ids(r).equals(List.of(10, 11)));

        // Test 2 (acceptance test 2): no filter -> all approved, sponsored first
        r = VendorCatalogSearch.search(all, null, null, null);
        check("2. no filter -> [10, 20, 11, 21]", ids(r).equals(List.of(10, 20, 11, 21)));

        // Test 3 (acceptance test 4): catering in Eilat -> empty list
        r = VendorCatalogSearch.search(all, ServiceType.CATERING, "Eilat", null);
        check("3. catering + Eilat -> empty", r.isEmpty());

        // Test 4 (acceptance test 5): photographer in Haifa -> only 21 (sponsored 20 is in Tel Aviv)
        r = VendorCatalogSearch.search(all, ServiceType.PHOTOGRAPHER, "Haifa", null);
        check("4. photographer + Haifa -> [21]", ids(r).equals(List.of(21)));

        // Test 5: blocked vendor is never shown
        r = VendorCatalogSearch.search(all, null, null, "blocked");
        check("5. blocked vendor not shown", r.isEmpty());

        // Test 6: free text, upper/lower case does not matter
        r = VendorCatalogSearch.search(all, null, null, "ALON");
        check("6. text 'ALON' -> [10]", ids(r).equals(List.of(10)));

        // Test 7: city with different case and spaces
        r = VendorCatalogSearch.search(all, ServiceType.DJ, "  haifa ", null);
        check("7. city ' haifa ' -> [10, 11]", ids(r).equals(List.of(10, 11)));

        // Test 8: empty strings = no filter
        r = VendorCatalogSearch.search(all, null, "", "  ");
        check("8. empty strings = no filter", r.size() == 4);

        // Test 9: the result holds copies, not the server's objects
        r = VendorCatalogSearch.search(all, ServiceType.DJ, "Haifa", "alon");
        check("9. returns a copy", r.size() == 1 && r.get(0) != alon && r.get(0).getId() == 10);

        // Test 10: null list -> empty result, no crash
        r = VendorCatalogSearch.search(null, null, null, null);
        check("10. null list -> empty", r.isEmpty());

        System.out.println();
        System.out.println("Passed: " + passed + ", Failed: " + failed);
    }

    private static List<Integer> ids(List<Vendor> vendors) {
        List<Integer> ids = new ArrayList<>();
        for (Vendor v : vendors) {
            ids.add(v.getId());
        }
        return ids;
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            System.out.println("FAIL  " + name);
        }
    }
}