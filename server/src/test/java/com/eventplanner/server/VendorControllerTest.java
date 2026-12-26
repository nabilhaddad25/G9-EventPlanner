package com.eventplanner.server;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.eventplanner.common.entity.ContactDetails;
import com.eventplanner.common.entity.ServiceType;
import com.eventplanner.common.entity.Vendor;
import com.eventplanner.common.entity.VendorStatus;

/**
 * Driver for VendorController (PB-05). It runs without MySQL: StubVendorRepository
 * keeps the vendors in memory instead of the real database.
 * To run: right click -> Run As -> Java Application.
 */
public class VendorControllerTest {

	/** Stub: answers like VendorRepository, but from a list in memory. */
	private static class StubVendorRepository extends VendorRepository {
		private final List<Vendor> vendors = new ArrayList<>();

		void add(int id, VendorStatus status) {
			vendors.add(new Vendor(id, "vendor " + id, List.of(ServiceType.DJ), "חיפה", status, false, 0,
					new ContactDetails("contact", "050-1234567", "a@example.com", "")));
		}

		// the stub returns copies, like the database: changing a returned vendor does not save it

		@Override
		public Vendor findById(int vendorId) {
			for (Vendor v : vendors) {
				if (v.getId() == vendorId) {
					return new Vendor(v);
				}
			}
			return null;
		}

		@Override
		public List<Vendor> findByStatus(VendorStatus status) {
			List<Vendor> result = new ArrayList<>();
			for (Vendor v : vendors) {
				if (v.getStatus() == status) {
					result.add(new Vendor(v));
				}
			}
			return result;
		}

		@Override
		public boolean updateStatus(int vendorId, VendorStatus status) {
			for (Vendor v : vendors) {
				if (v.getId() == vendorId) {
					v.setStatus(status);
					return true;
				}
			}
			return false;
		}
	}

	private static int passed = 0;
	private static int failed = 0;

	private static void check(String name, boolean ok) {
		System.out.println((ok ? "PASS  " : "FAIL  ") + name);
		if (ok) {
			passed++;
		} else {
			failed++;
		}
	}

	public static void main(String[] args) throws SQLException {
		StubVendorRepository repo = new StubVendorRepository();
		repo.add(10, VendorStatus.APPROVED);
		repo.add(12, VendorStatus.PENDING_APPROVAL);
		repo.add(13, VendorStatus.BLOCKED);
		repo.add(15, VendorStatus.PENDING_APPROVAL);
		VendorController controller = new VendorController(repo);

		List<Vendor> pending = controller.getPendingVendors();
		check("only waiting vendors are listed",
				pending.size() == 2 && pending.get(0).getId() == 12 && pending.get(1).getId() == 15);

		check("a waiting vendor can be approved", controller.approveVendor(12));
		check("the approval is saved", repo.findById(12).getStatus() == VendorStatus.APPROVED);
		check("a waiting vendor can be rejected", controller.rejectVendor(15));
		check("the rejection is saved", repo.findById(15).getStatus() == VendorStatus.REJECTED);
		check("the waiting list is now empty", controller.getPendingVendors().isEmpty());

		check("an approved vendor cannot be approved again", !controller.approveVendor(12));
		check("an approved vendor cannot be rejected", !controller.rejectVendor(10));
		check("a blocked vendor cannot be approved", !controller.approveVendor(13));
		check("the blocked vendor stays blocked", repo.findById(13).getStatus() == VendorStatus.BLOCKED);
		check("a vendor that does not exist cannot be approved", !controller.approveVendor(999));

		boolean refused = false;
		try {
			repo.findById(13).approve();
		} catch (IllegalStateException e) {
			refused = true;
		}
		check("Vendor.approve refuses a vendor that is not waiting", refused);

		System.out.println(passed + " passed, " + failed + " failed");
		if (failed > 0) {
			System.exit(1);
		}
	}
}
