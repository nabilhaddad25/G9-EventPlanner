package com.eventplanner.common.protocol;

import com.eventplanner.common.entity.ContactDetails;
import com.eventplanner.common.entity.Vendor;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The single object type sent through OCSF in both directions.
 * Use the static factory methods to build messages - they guarantee the payload type that
 * {@link MessageType} documents for each message.
 */
public final class Message implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final MessageType type;
    private final Serializable payload;
    private final String text;

    public Message(MessageType type, Serializable payload, String text) {
        this.type = Objects.requireNonNull(type, "type");
        this.payload = payload;
        this.text = text;
    }

    public Message(MessageType type) {
        this(type, null, null);
    }

    // ---------------------------------------------------------------- factories: client -> server

    public static Message getAllVendors() {
        return new Message(MessageType.GET_ALL_VENDORS);
    }

    public static Message updateContact(int vendorId, ContactDetails contact) {
        return new Message(MessageType.UPDATE_VENDOR_CONTACT, new UpdateContactRequest(vendorId, contact), null);
    }

    // ---------------------------------------------------------------- factories: server -> client

    /** Copies every vendor, so later changes on the server never leak into a sent message. */
    public static Message vendorList(List<Vendor> vendors) {
        ArrayList<Vendor> copy = new ArrayList<>(vendors.size());
        for (Vendor vendor : vendors) {
            copy.add(new Vendor(vendor));
        }
        return new Message(MessageType.VENDOR_LIST, copy, null);
    }

    public static Message updateSuccess(Vendor updatedVendor, String text) {
        return new Message(MessageType.UPDATE_SUCCESS, new Vendor(updatedVendor), text);
    }

    public static Message updateFailed(int vendorId, String reason) {
        return new Message(MessageType.UPDATE_FAILED, vendorId, reason);
    }

    public static Message error(String reason) {
        return new Message(MessageType.ERROR, null, reason);
    }

    // ---------------------------------------------------------------- accessors

    public MessageType getType() {
        return type;
    }

    public Serializable getPayload() {
        return payload;
    }

    /** Human-readable text (success / failure reason). May be {@code null}. */
    public String getText() {
        return text;
    }

    /** Payload of {@link MessageType#VENDOR_LIST}; an empty list if the payload is missing or invalid. */
    public List<Vendor> getVendorList() {
        List<Vendor> result = new ArrayList<>();
        if (payload instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Vendor vendor) {
                    result.add(vendor);
                }
            }
        }
        return result;
    }

    /** Payload of {@link MessageType#UPDATE_SUCCESS}, or {@code null}. */
    public Vendor getVendor() {
        return payload instanceof Vendor vendor ? vendor : null;
    }

    /** Payload of {@link MessageType#UPDATE_VENDOR_CONTACT}, or {@code null}. */
    public UpdateContactRequest getUpdateRequest() {
        return payload instanceof UpdateContactRequest request ? request : null;
    }

    @Override
    public String toString() {
        return "Message{type=" + type + ", payload=" + payload + ", text='" + text + "'}";
    }
}
