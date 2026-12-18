package com.eventplanner.common.entity;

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
