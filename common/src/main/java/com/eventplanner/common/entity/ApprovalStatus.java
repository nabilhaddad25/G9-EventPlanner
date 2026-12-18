package com.eventplanner.common.entity;

public enum ApprovalStatus {
	PENDING("ממתין לאישור"),
	APPROVED("אושר"),
	REJECTED("נדחה");
	private final String displayName;
	
	 ApprovalStatus(String displayName) {
     this.displayName = displayName;
 }

 public String getDisplayName() {
     return displayName;
 }

}
