package com.eventplanner.common.entity;

/**
 * The state of an event: still being planned, or closed.
 */
public enum EventStatus {
	PLANNING("בתכנון"),
	CLOSED("סגור");
	private final String displayName;
	EventStatus(String displayName) {
	        this.displayName = displayName;
	    }

	    public String getDisplayName() {
	        return displayName;
	    }

}
