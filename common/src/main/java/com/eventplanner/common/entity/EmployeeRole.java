package com.eventplanner.common.entity;

public enum EmployeeRole {
	SERVICE_REP("נציגת שירות לקוחות"),
	ADMIN("מנהלת המערכת");
	private final String displayName;
	
	 EmployeeRole(String displayName) {
       this.displayName = displayName;
   }

   public String getDisplayName() {
       return displayName;
   }

}
