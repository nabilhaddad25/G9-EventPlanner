  package com.eventplanner.common.entity;

public enum CancelReason {
	VENDOR_DISSATISFACTION("אי-שביעות רצון מהספק"),
	CHANGE_OF_PLANS("שינוי תוכניות"),
	EVENT_CANCELLED("האירוע בוטל"),
	VENDOR_BLOCKED("הספק נחסם"),
	OTHER("אחר");
	private final String displayName;
	
	CancelReason(String displayName) {
       this.displayName = displayName;
   }

   public String getDisplayName() {
       return displayName;
   }

}
