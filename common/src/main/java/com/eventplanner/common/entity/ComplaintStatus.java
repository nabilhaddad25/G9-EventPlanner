package com.eventplanner.common.entity;

public enum ComplaintStatus {
	SUBMITTED("הוגשה"),
	IN_REVIEW("בבדיקה"),
	AWAITING_ADMIN("ממתינה לאישור המנהלת"),
	RESOLVED("טופלה");
	private final String displayName;
	
	ComplaintStatus(String displayName) {
    this.displayName = displayName;
}

public String getDisplayName() {
    return displayName;
}
	

}
