package com.eventplanner.server;

import java.sql.SQLException;
import java.util.List;

import com.eventplanner.common.entity.ContactDetails;
import com.eventplanner.common.entity.Vendor;
import com.eventplanner.common.entity.VendorStatus;

/**
 * Loads and updates vendors in MySQL through the ORM: the list of all vendors
 * and updating a vendor's contact details.
 */
public class VendorRepository {

	private DatabaseConnection db() {
		return DatabaseConnection.getInstance();
	}

	public List<Vendor> findAll() throws SQLException {
		return db().read(em -> em.createQuery("SELECT v FROM Vendor v ORDER BY v.id", Vendor.class)
				.getResultList());
	}

	/** Returns the updated vendor, or null if there is no vendor with this id. */
	public Vendor updateContact(int vendorId, ContactDetails contact) throws SQLException {
		return db().inTransaction(em -> {
			Vendor vendor = em.find(Vendor.class, vendorId);
			if (vendor != null) {
				vendor.setContact(contact);
			}
			return vendor;
		});
	}

	/** Returns the vendor with this number, or null if there is none. */
	public Vendor findById(int vendorId) throws SQLException {
		return db().read(em -> em.find(Vendor.class, vendorId));
	}

	/** Returns only the vendors in this status, for example those waiting for approval. */
	public List<Vendor> findByStatus(VendorStatus status) throws SQLException {
		return db().read(em -> em
				.createQuery("SELECT v FROM Vendor v WHERE v.status = :status ORDER BY v.id", Vendor.class)
				.setParameter("status", status)
				.getResultList());
	}

	/** Saves a vendor's new status. Returns false if the vendor does not exist. */
	public boolean updateStatus(int vendorId, VendorStatus status) throws SQLException {
		return db().inTransaction(em -> {
			Vendor vendor = em.find(Vendor.class, vendorId);
			if (vendor == null) {
				return false;
			}
			vendor.setStatus(status);
			return true;
		});
	}
}
