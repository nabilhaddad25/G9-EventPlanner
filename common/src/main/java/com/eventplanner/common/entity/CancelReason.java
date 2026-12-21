  package com.eventplanner.common.entity;

/**
 * Why an order was cancelled (Req 6.19). VENDOR_BLOCKED means no cancellation fee (Req 6.17).
 */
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
