package com.eventplanner.common.entity;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * A service vendor in the EventPlanner catalog (Req 1.1, 3.1).
 * This is the object the server sends to the client inside a {@code VENDOR_LIST} message.
 */
public class Vendor implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private int id;
    private String name;
    private ArrayList<ServiceType> serviceTypes;
    private String city;
    private VendorStatus status;
    private boolean sponsored;
    private double rating;
    private ContactDetails contact;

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
