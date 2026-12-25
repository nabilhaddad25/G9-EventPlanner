package com.eventplanner.common.entity;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.Table;

/**
 * A price quote a vendor submits in a negotiation (SUC-10).
 * Includes the service, date and time, price, discount, deposit,
 * deposit deadline and cancellation terms.
 */
@Entity
@Table(name = "price_quotes")
public class PriceQuote implements Serializable {
	private static final long serialVersionUID = 1L;
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private int id;

	private int version;

	@Enumerated(EnumType.STRING)
	@Column(name = "service_type")
	private ServiceType serviceType;

	@Column(name = "service_date")
	private LocalDate serviceDate;

	@Column(name = "start_time")
	private LocalTime startTime;

	@Column(name = "end_time")
	private LocalTime endTime;

	private double price;

	@Column(name = "discount_percent")
	private double discountPercent;

	@Column(name = "deposit_amount")
	private double depositAmount;

	@Column(name = "deposit_deadline")
	private LocalDate depositDeadline;

	// The cancellation terms, stored as rows of table cancellation_terms:
	// days before the service -> fee percent. getCancellationPolicy() wraps them in a CancellationPolicy.
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "cancellation_terms", joinColumns = @JoinColumn(name = "quote_id"))
	@MapKeyColumn(name = "days_before")
	@Column(name = "fee_percent")
	@Fetch(FetchMode.SUBSELECT)
	private Map<Integer, Double> feeByDaysBefore = new HashMap<>();

	/** Needed by the ORM. */
	protected PriceQuote() {
	}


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
		setCancellationPolicy(cancellationPolicy);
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
	/** The cancellation terms of this quote (never null; no terms = no fee). */
	public CancellationPolicy getCancellationPolicy() {
		return new CancellationPolicy(new TreeMap<>(feeByDaysBefore));
	}

	public void setCancellationPolicy(CancellationPolicy cancellationPolicy) {
		feeByDaysBefore = new HashMap<>();
		if (cancellationPolicy != null) {
			feeByDaysBefore.putAll(cancellationPolicy.getFeeByDaysBefore());
		}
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


	/** Before sending to the client: a plain HashMap instead of Hibernate's map class. */
	private void writeObject(ObjectOutputStream out) throws IOException {
		feeByDaysBefore = new HashMap<>(feeByDaysBefore);
		out.defaultWriteObject();
	}
}
