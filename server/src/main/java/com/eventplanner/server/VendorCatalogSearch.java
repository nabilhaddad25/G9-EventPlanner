package com.eventplanner.server;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import com.eventplanner.common.entity.ServiceType;
import com.eventplanner.common.entity.Vendor;
import com.eventplanner.common.entity.VendorStatus;

/**
 * PB-01: search in the vendor catalog.
 * Shows only approved vendors (Req 2.7), filters by service type, city and free text,
 * and puts sponsored vendors first (Req 4.10) - only if they match the filter (Req 4.12).
 */
public class VendorCatalogSearch {

    /**
     * @param allVendors  all vendors in the system
     * @param serviceType null = any type
     * @param city        null or empty = any city
     * @param text        null or empty = no text filter (searched in the vendor name)
     * @return copies of the matching vendors, sponsored first
     */
    public static List<Vendor> search(List<Vendor> allVendors, ServiceType serviceType,
                                      String city, String text) {
        List<Vendor> result = new ArrayList<>();
        if (allVendors == null) {
            return result;
        }
        for (Vendor v : allVendors) {
            if (v.getStatus() != VendorStatus.APPROVED) {
                continue; // pending or blocked vendors are not shown
            }
            if (serviceType != null && !v.getServiceTypes().contains(serviceType)) {
                continue;
            }
            if (!isEmpty(city) && !v.getCity().trim().equalsIgnoreCase(city.trim())) {
                continue;
            }
            if (!isEmpty(text) && !lower(v.getName()).contains(lower(text.trim()))) {
                continue;
            }
            result.add(new Vendor(v)); // send a copy, not the object the server keeps
        }
        // sponsored first; the rest keep their original order (sort is stable)
        result.sort(Comparator.comparing(v -> !v.isSponsored()));
        return result;
    }

    private static boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static String lower(String s) {
        return s.toLowerCase(Locale.ROOT);
    }
}