package com.eventplanner.common.entity;
/**
 * The handling a service representative recommends for a complaint: warn the vendor, a discount, or compensation.
 */
public enum RecommendationType {
	WARN_VENDOR("התרעה לספק"),
	DISCOUNT("הנחה ללקוח"),
	COMPENSATION("פיצוי ללקוח");
	private final String displayName;
	
	RecommendationType(String displayName) {
    this.displayName = displayName;
}

public String getDisplayName() {
    return displayName;
}

}
