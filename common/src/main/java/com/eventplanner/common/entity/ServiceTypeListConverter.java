package com.eventplanner.common.entity;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * ORM converter for {@link Vendor#getServiceTypes()}: the vendors table keeps the list
 * in one text column, e.g. [EVENT_HALL, CATERING] is stored as "EVENT_HALL,CATERING".
 * Used by the server when it reads and saves vendors.
 */
@Converter
public class ServiceTypeListConverter implements AttributeConverter<List<ServiceType>, String> {

	@Override
	public String convertToDatabaseColumn(List<ServiceType> types) {
		List<String> names = new ArrayList<>();
		for (ServiceType type : types) {
			names.add(type.name());
		}
		return String.join(",", names);
	}

	@Override
	public List<ServiceType> convertToEntityAttribute(String column) {
		List<ServiceType> types = new ArrayList<>();
		for (String name : column.split(",")) {
			if (!name.isBlank()) {
				types.add(ServiceType.valueOf(name.trim()));
			}
		}
		return types;
	}
}
