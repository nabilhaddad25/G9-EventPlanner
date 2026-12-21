package com.eventplanner.server;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.eventplanner.common.entity.ContactDetails;
import com.eventplanner.common.entity.ServiceType;
import com.eventplanner.common.entity.Vendor;
import com.eventplanner.common.entity.VendorStatus; 

/**
 * Loads and updates vendors in MySQL: the list of all vendors
 * and updating a vendor's contact details.
 */
public class VendorRepository {

 
private Connection getConnection() throws SQLException {
	return DatabaseConnection.getInstance().getConnection();
}
public List<Vendor> findAll() throws SQLException {
    List<Vendor> result = new ArrayList<>();
    try (Connection conn = getConnection();
         PreparedStatement stmt = conn.prepareStatement("SELECT * FROM vendors ORDER BY id")) {
        ResultSet rs = stmt.executeQuery();
        while (rs.next()) {
            int id = rs.getInt("id");
            String name = rs.getString("name");
            String service_types = rs.getString("service_types");
            String city = rs.getString("city");
            String status = rs.getString("status");
            boolean sponsored = rs.getBoolean("sponsored");
            double rating = rs.getDouble("rating");
            String contact_name = rs.getString("contact_name");
            String phone = rs.getString("phone");
            String email = rs.getString("email");
            String address = rs.getString("address");
            ContactDetails contact = new ContactDetails(contact_name, phone, email, address);            
            VendorStatus vendorStatus = VendorStatus.valueOf(status);
            List<ServiceType> serviceTypes = new ArrayList<>();
            for (String type : service_types.split(",")) {
                serviceTypes.add(ServiceType.valueOf(type.trim()));
            }

            // בונים את הספק ומוסיפים לרשימה
            Vendor vendor = new Vendor(id, name, serviceTypes, city, vendorStatus, sponsored, rating, contact);
            result.add(vendor);
        }
    }
    return result;
}
public Vendor updateContact(int vendorID, ContactDetails contact) throws SQLException {
    try (Connection conn = getConnection();
         PreparedStatement stmt = conn.prepareStatement(
                 "UPDATE vendors SET contact_name=?, phone=?, email=?, address=? WHERE id=?")) {
        stmt.setString(1, contact.getContactName());
        stmt.setString(2, contact.getPhone());
        stmt.setString(3, contact.getEmail());
        stmt.setString(4, contact.getAddress());
        stmt.setInt(5, vendorID);
        int updatedRows = stmt.executeUpdate();
        if (updatedRows == 0) {
            return null;              
    }                                 

    // העדכון הצליח: מחפשים את הספק המעודכן ומחזירים אותו
    for (Vendor v : findAll()) {
        if (v.getId() == vendorID) {
            return v;
        }
    }
    return null;
}
}
}
 


 