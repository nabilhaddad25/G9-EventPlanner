package com.eventplanner.common.entity;

/**
 * A guest's answer to the invitation: pending, attending, or not attending.
 */
public enum RsvpStatus {
	PENDING("טרם השיב"),
	ATTENDING("מגיע"),
	NOT_ATTENDING("לא מגיע");
	private final String displayName;
	
	 RsvpStatus(String displayName) {
      this.displayName = displayName;
  }

  public String getDisplayName() {
      return displayName;
  }

}
