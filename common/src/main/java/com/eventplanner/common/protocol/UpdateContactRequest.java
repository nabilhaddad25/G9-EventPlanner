package com.eventplanner.common.protocol;

import com.eventplanner.common.entity.ContactDetails;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Payload of {@link MessageType#UPDATE_VENDOR_CONTACT}: which vendor to update and its new
 * contact details. Only contact details travel to the server, so the client cannot change
 * any other vendor field (name, status, sponsorship...).
 */
public final class UpdateContactRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final int vendorId;
    private final ContactDetails contact;

    public UpdateContactRequest(int vendorId, ContactDetails contact) {
        this.vendorId = vendorId;
        this.contact = Objects.requireNonNull(contact, "contact");
    }

    public int getVendorId() {
        return vendorId;
    }

    public ContactDetails getContact() {
        return contact;
    }

    @Override
    public String toString() {
        return "UpdateContactRequest{vendorId=" + vendorId + ", contact=" + contact + '}';
    }
}
