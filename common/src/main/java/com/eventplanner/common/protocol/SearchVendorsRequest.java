package com.eventplanner.common.protocol;

import java.io.Serializable;

import com.eventplanner.common.entity.ServiceType;

/**
 * Request box for SEARCH_VENDORS (PB-01): the catalog filters.
 * Any field may be null, which means "do not filter by it";
 * (null, null, null) returns every approved vendor that is not blocked.
 */

public class SearchVendorsRequest implements Serializable {
	
	private static final long serialVersionUID = 1L;
	private final ServiceType serviceType;
	private final String city;
	private final String text;
	
	public SearchVendorsRequest(ServiceType serviceType, String city, String text) {
		this.serviceType = serviceType;
		this.city = city;
		this.text = text;
	}
	
	public ServiceType getServiceType() {
		return serviceType;
	}
	public String getCity() {
		return city;
	}
	public String getText() {
		return text;
	}

	@Override
	public String toString() {
		return "SearchVendorsRequest [serviceType=" + serviceType + ", city=" + city + ", text=" + text + "]";
	}
	
	

}
