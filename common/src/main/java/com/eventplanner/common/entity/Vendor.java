package com.eventplanner.common.entity;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A service vendor in the EventPlanner catalog (Req 1.1, 3.1).
 * This is the object the server sends to the client inside a {@code VENDOR_LIST} message.
 */
@Entity
@Table(name = "vendors")
public class Vendor implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    private int id;

    private String name;

    // one column, e.g. "EVENT_HALL,CATERING" - see ServiceTypeListConverter
    @Convert(converter = ServiceTypeListConverter.class)
    @Column(name = "service_types")
    private List<ServiceType> serviceTypes;

    private String city;

    @Enumerated(EnumType.STRING)
    private VendorStatus status;

    private boolean sponsored;

    private double rating;

    // columns contact_name, phone, email, address of the same table
    @Embedded
    private ContactDetails contact;

    /** Needed by the ORM. */
    protected Vendor() {
    }

    public Vendor(int id, String name, List<ServiceType> serviceTypes, String city,
                  VendorStatus status, boolean sponsored, double rating, ContactDetails contact) {
        this.id = id;
        this.name = Objects.requireNonNull(name, "name");
        this.serviceTypes = new ArrayList<>(Objects.requireNonNull(serviceTypes, "serviceTypes"));
        this.city = Objects.requireNonNull(city, "city");
        this.status = Objects.requireNonNull(status, "status");
        this.sponsored = sponsored;
        this.rating = rating;
        this.contact = Objects.requireNonNull(contact, "contact");
    }

    /** Copy constructor - the server should send copies, never the objects it keeps. */
    public Vendor(Vendor other) {
        this(other.id, other.name, other.serviceTypes, other.city, other.status,
                other.sponsored, other.rating, other.contact);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = Objects.requireNonNull(name, "name");
    }

    /** A vendor may offer more than one type of service (Req 1.5). */
    public List<ServiceType> getServiceTypes() {
        return new ArrayList<>(serviceTypes);
    }

    public void setServiceTypes(List<ServiceType> serviceTypes) {
        this.serviceTypes = new ArrayList<>(Objects.requireNonNull(serviceTypes, "serviceTypes"));
    }

    /** Hebrew names of all service types, e.g. "אולם / גן אירועים, קייטרינג". */
    public String getServiceTypesDisplay() {
        return serviceTypes.stream()
                .map(ServiceType::getDisplayName)
                .collect(Collectors.joining(", "));
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = Objects.requireNonNull(city, "city");
    }

    public VendorStatus getStatus() {
        return status;
    }

    public void setStatus(VendorStatus status) {
        this.status = Objects.requireNonNull(status, "status");
    }

    /** The system manager approves a waiting vendor (SUC-18, Req 2.13). */
    public void approve() {
        requirePending();
        status = VendorStatus.APPROVED;
    }

    /** The system manager rejects a waiting vendor (PB-05). */
    public void reject() {
        requirePending();
        status = VendorStatus.REJECTED;
    }

    private void requirePending() {
        if (status != VendorStatus.PENDING_APPROVAL) {
            throw new IllegalStateException("Vendor " + id + " is not waiting for approval: " + status);
        }
    }

    /** Paid promotion - must be clearly marked in the GUI (Req 4.10, 4.11). */
    public boolean isSponsored() {
        return sponsored;
    }

    public void setSponsored(boolean sponsored) {
        this.sponsored = sponsored;
    }

    /** Average customer rating; 0 means "no rating yet". */
    public double getRating() {
        return rating;
    }

    public void setRating(double rating) {
        this.rating = rating;
    }

    public ContactDetails getContact() {
        return contact;
    }

    public void setContact(ContactDetails contact) {
        this.contact = Objects.requireNonNull(contact, "contact");
    }

    @Override
    public String toString() {
        return "Vendor{id=" + id + ", name='" + name + "', serviceTypes=" + serviceTypes
                + ", city='" + city + "', status=" + status + ", sponsored=" + sponsored
                + ", rating=" + rating + ", contact=" + contact + '}';
    }
}
