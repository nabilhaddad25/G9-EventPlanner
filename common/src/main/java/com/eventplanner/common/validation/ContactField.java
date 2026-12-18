package com.eventplanner.common.validation;

/** The editable contact-detail fields, used to report a validation error per field. */
public enum ContactField {
    CONTACT_NAME("איש קשר"),
    PHONE("טלפון"),
    EMAIL("אימייל"),
    ADDRESS("כתובת");

    private final String displayName;

    ContactField(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
