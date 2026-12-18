package com.eventplanner.server;

import java.util.List;

import com.eventplanner.common.entity.Vendor;

public class RepositoryTest {

    public static void main(String[] args) throws Exception {
        VendorRepository repo = new VendorRepository();

        List<Vendor> vendors = repo.findAll();
        System.out.println("Vendors found: " + vendors.size());

        for (Vendor v : vendors) {
            System.out.println(v.getId() + " | " + v.getName() + " | " + v.getStatus()
                    + " | " + v.getServiceTypes() + " | " + v.getContact().getPhone());
        }
    }
}
