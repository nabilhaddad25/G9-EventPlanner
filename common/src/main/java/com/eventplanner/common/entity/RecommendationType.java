package com.eventplanner.common.entity;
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
