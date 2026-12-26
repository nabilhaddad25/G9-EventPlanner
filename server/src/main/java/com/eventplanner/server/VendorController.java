package com.eventplanner.server;

import java.sql.SQLException;
import java.util.List;

import com.eventplanner.common.entity.Vendor;
import com.eventplanner.common.entity.VendorStatus;

/**
 * Server logic of vendors. PB-05 (SUC-18): the system manager sees the vendors
 * that wait for approval and approves or rejects each one.
 */
public class VendorController {
	private final VendorRepository vendorRepo;

	public VendorController() {
		this(new VendorRepository());
	}

	/** Lets a test pass a stub repository instead of the real database. */
	public VendorController(VendorRepository vendorRepo) {
		this.vendorRepo = vendorRepo;
	}

	public List<Vendor> getPendingVendors() throws SQLException {
		return vendorRepo.findByStatus(VendorStatus.PENDING_APPROVAL);
	}

	/** Returns false if the vendor does not exist or is not waiting for approval. */
	public boolean approveVendor(int vendorId) throws SQLException {
		Vendor v = vendorRepo.findById(vendorId);
		if (v == null || v.getStatus() != VendorStatus.PENDING_APPROVAL) {
			return false;
		}
		v.approve();
		return vendorRepo.updateStatus(vendorId, v.getStatus());
	}

	/** Returns false if the vendor does not exist or is not waiting for approval. */
	public boolean rejectVendor(int vendorId) throws SQLException {
		Vendor v = vendorRepo.findById(vendorId);
		if (v == null || v.getStatus() != VendorStatus.PENDING_APPROVAL) {
			return false;
		}
		v.reject();
		return vendorRepo.updateStatus(vendorId, v.getStatus());
	}
}
