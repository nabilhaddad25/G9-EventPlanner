package com.eventplanner.common.entity;

/**
 * Kinds of services a vendor can offer (Req 1.1). A vendor may offer more than one (Req 1.5),
 * and new kinds can be added here without changing the rest of the system (Req 1.6).
 */
public enum ServiceType {
    EVENT_HALL("אולם / גן אירועים"),
    DJ("תקליטן"),
    CATERING("קייטרינג"),
    PHOTOGRAPHER("צלם"),
    FLORIST("פרחים ועיצוב");

    private final String displayName;

    ServiceType(String displayName) {
        this.displayName = displayName;
    }

    /** Hebrew name shown in the GUI. */
    public String getDisplayName() {
        return displayName;
    }
}
