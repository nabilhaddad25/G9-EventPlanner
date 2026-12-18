package com.eventplanner.common.entity;

import java.io.Serializable;
import java.util.TreeMap;

public class CancellationPolicy implements Serializable {
	
	private static final long serialVersionUID = 1L;
	private TreeMap<Integer,Double> feeByDaysBefore;

	public CancellationPolicy(TreeMap<Integer, Double> feeByDaysBefore) {
		this.feeByDaysBefore = feeByDaysBefore;
	}

	
	public TreeMap<Integer, Double> getFeeByDaysBefore() {
		return feeByDaysBefore;
	}
	public double calculateFee(double price, int daysLeft) {
	    Integer threshold = feeByDaysBefore.floorKey(daysLeft);
	    if (threshold == null) {
	        return 0;
	    }
	    double percent = feeByDaysBefore.get(threshold);
	    return price * percent / 100;
	}
	 
}
