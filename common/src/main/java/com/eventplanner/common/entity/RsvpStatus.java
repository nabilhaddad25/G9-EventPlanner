package com.eventplanner.common.entity;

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
