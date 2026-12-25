package com.eventplanner.server;

import java.sql.SQLException;
import java.util.List;

import com.eventplanner.common.entity.ContactDetails;
import com.eventplanner.common.entity.Vendor;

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
}
