package com.eventplanner.common.entity;

/**
 * A decision waiting for approval (a review or a complaint recommendation): pending, approved, or rejected.
 */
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
