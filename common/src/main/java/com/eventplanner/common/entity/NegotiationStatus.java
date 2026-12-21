package com.eventplanner.common.entity;

/**
 * The state of a negotiation: open, agreed, or ended without a deal.
 */
public enum NegotiationStatus {
	OPEN("פתוח"),
	AGREED("הושגה הסכמה"),
	ENDED_NO_DEAL("הסתיים ללא עסקה");
	private final String displayName;
	
	 NegotiationStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

}
