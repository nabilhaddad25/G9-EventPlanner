package com.eventplanner.common.entity;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * A vendor's contact details - the part of the vendor that the prototype lets the user edit.
 * Immutable: an edit creates a new instance, so an object that was already sent over the
 * network can never change afterwards.
 * Stored inside the vendors table (an embedded part of {@link Vendor}).
 */
@Embeddable
public final class ContactDetails implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    // not final, because the ORM fills the fields after it creates the object; there are no setters
    @Column(name = "contact_name")
    private String contactName;

    private String phone;

    private String email;

    private String address;

    /** Needed by the ORM. */
    protected ContactDetails() {
        this("", "", "", "");
    }

    public ContactDetails(String contactName, String phone, String email, String address) {
        this.contactName = nullToEmpty(contactName);
        this.phone = nullToEmpty(phone);
        this.email = nullToEmpty(email);
        this.address = nullToEmpty(address);
    }

    public String getContactName() {
        return contactName;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    /** Optional - may be an empty string, never {@code null}. */
    public String getAddress() {
        return address;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ContactDetails that)) {
            return false;
        }
        return contactName.equals(that.contactName)
                && phone.equals(that.phone)
                && email.equals(that.email)
                && address.equals(that.address);
    }

    @Override
    public int hashCode() {
        return Objects.hash(contactName, phone, email, address);
    }

    @Override
    public String toString() {
        return "ContactDetails{contactName='" + contactName + "', phone='" + phone
                + "', email='" + email + "', address='" + address + "'}";
    }
}
