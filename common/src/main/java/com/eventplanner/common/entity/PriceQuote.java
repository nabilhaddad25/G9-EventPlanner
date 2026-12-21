package com.eventplanner.common.entity;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * A price quote a vendor submits in a negotiation (SUC-10).
 * Includes the service, date and time, price, discount, deposit,
 * deposit deadline and cancellation terms.
 */
public class PriceQuote implements Serializable {
	private static final long serialVersionUID = 1L;
	private int id;
	private int version;
	private ServiceType serviceType;
	private LocalDate serviceDate;
	private LocalTime startTime;
	private LocalTime endTime;
	private double price;
	private double discountPercent;
	private double depositAmount;
	private LocalDate depositDeadline;
	private CancellationPolicy cancellationPolicy;

	public PriceQuote(int id, int version, ServiceType serviceType, LocalDate serviceDate, LocalTime startTime,
			LocalTime endTime, double price, double discountPercent, double depositAmount, LocalDate depositDeadline,CancellationPolicy cancellationPolicy) {
		this.id = id;
		this.version = version;
		this.serviceType = serviceType;
		this.serviceDate = serviceDate;
		this.startTime = startTime;
		this.endTime = endTime;
		this.price = price;
		this.discountPercent = discountPercent;
		this.depositAmount = depositAmount;
		this.depositDeadline = depositDeadline;
		this.cancellationPolicy=cancellationPolicy;
	}

	public int getId() {
		return id;
	}
	public void setId(int id) {
		this.id = id;
	}
	public int getVersion() {
		return version;
	}
	public void setVersion(int version) {
		this.version = version;
	}
	public ServiceType getServiceType() {
		return serviceType;
	}
	public void setServiceType(ServiceType serviceType) {
		this.serviceType = serviceType;
	}
	public LocalDate getServiceDate() {
		return serviceDate;
	}
	public void setServiceDate(LocalDate serviceDate) {
		this.serviceDate = serviceDate;
	}
	public LocalTime getStartTime() {
		return startTime;
	}
	public void setStartTime(LocalTime startTime) {
		this.startTime = startTime;
	}
	public LocalTime getEndTime() {
		return endTime;
	}
	public void setEndTime(LocalTime endTime) {
		this.endTime = endTime;
	}
	public double getPrice() {
		return price;
	}
	public void setPrice(double price) {
		this.price = price;
	}
	public double getDiscountPercent() {
		return discountPercent;
	}
	public void setDiscountPercent(double discountPercent) {
		this.discountPercent = discountPercent;
	}
	public double getDepositAmount() {
		return depositAmount;
	}
	public void setDepositAmount(double depositAmount) {
		this.depositAmount = depositAmount;
	}
	public LocalDate getDepositDeadline() {
		return depositDeadline;
	}
	public void setDepositDeadline(LocalDate depositDeadline) {
		this.depositDeadline = depositDeadline;
	}
	public CancellationPolicy getCancellationPolicy() {
		return cancellationPolicy;
	}
	public void setCancellationPolicy(CancellationPolicy cancellationPolicy) {
		this.cancellationPolicy=cancellationPolicy;
	}
	public double getFinalPrice() {
	    return price * (1 - discountPercent / 100);
	}
	public boolean requiresDeposit() {
		return depositAmount > 0;
	}
	@Override
	public String toString() {
		return "PriceQuote [id=" + id + ", version=" + version + ", serviceType=" + serviceType + ", serviceDate="
				+ serviceDate + ", startTime=" + startTime + ", endTime=" + endTime + ", price=" + price
				+ ", discountPercent=" + discountPercent + ", depositAmount=" + depositAmount + ", depositDeadline="
				+ depositDeadline + "]";
	}

}
