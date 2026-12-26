package com.eventplanner.common.entity;

/**
 * Life-cycle status of a vendor: a new vendor waits for the system manager's approval
 * (Req 2.7, 2.13) and an approved vendor can later be blocked (Req 2.15, 6.13).
 * A vendor the manager did not approve is REJECTED (PB-05).
 */
public enum VendorStatus {
    PENDING_APPROVAL("ממתין לאישור"),
    APPROVED("מאושר"),
    BLOCKED("חסום"),
    REJECTED("נדחה");

    private final String displayName;

    VendorStatus(String displayName) {
        this.displayName = displayName;
    }

    /** Hebrew name shown in the GUI. */
    public String getDisplayName() {
        return displayName;
    }
}
