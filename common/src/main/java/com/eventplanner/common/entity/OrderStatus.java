package com.eventplanner.common.entity;

/**
 * The state of an order, from waiting for a deposit until the service is provided or cancelled.
 */
public enum OrderStatus {
	PENDING_DEPOSIT("ממתינה למקדמה"),
	CLOSED("סגורה"),
	EXPIRED("פקעה"),
	CANCELLED("בוטלה"),
	DELIVERED("סופקה"),
	NOT_DELIVERED("לא סופקה");
	private final String displayName;
	

    OrderStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

}
