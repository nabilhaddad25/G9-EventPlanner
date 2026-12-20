package com.eventplanner.server;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.TreeMap;

import com.eventplanner.common.entity.CancellationPolicy;
import com.eventplanner.common.entity.Negotiation;
import com.eventplanner.common.entity.Order;
import com.eventplanner.common.entity.Payment;
import com.eventplanner.common.entity.PriceQuote;
import com.eventplanner.common.entity.ServiceType;

public class OrderRepositoryTest {

    public static void main(String[] args) throws Exception {
        NegotiationRepository negRepo = new NegotiationRepository();
        OrderRepository orderRepo = new OrderRepository();

        // 1. a negotiation with a saved quote (an order needs a quote that is already in the DB)
        int vendorId = new VendorRepository().findAll().get(0).getId();
        Negotiation n = new Negotiation(0, vendorId, 1);
        negRepo.create(n);

        TreeMap<Integer, Double> fees = new TreeMap<>();
        fees.put(0, 100.0);
        fees.put(7, 50.0);
        fees.put(30, 0.0);
        PriceQuote q = new PriceQuote(0, 1, ServiceType.DJ,
                LocalDate.of(2027, 3, 15), LocalTime.of(20, 0), LocalTime.of(23, 59),
                5000, 10, 1000, LocalDate.of(2027, 2, 1),
                new CancellationPolicy(fees));
        negRepo.addQuote(n.getId(), q);
        System.out.println("Quote id: " + q.getId());

        // 2. create the order (event 1, customer 1)
        Order o = new Order(0, q, vendorId, 1, 1);
        orderRepo.create(o);
        System.out.println("Created order id: " + o.getId() + ", status: " + o.getStatus());

        // 3. the customer pays the deposit
        Payment deposit = new Payment(0, 1000, false, LocalDateTime.now());
        orderRepo.addPayment(o.getId(), deposit);
        System.out.println("Saved payment id: " + deposit.getId());

        // 4. close the order with 5% commission, then save the change
        o.close(5);
        orderRepo.update(o);

        // 5. load it back and check
        Order loaded = orderRepo.findById(o.getId());
        System.out.println("---- loaded from DB ----");
        System.out.println("Status: " + loaded.getStatus());
        System.out.println("Closed at: " + loaded.getClosedAt());
        System.out.println("Service: " + loaded.getQuote().getServiceType() + ", final price: " + loaded.getQuote().getFinalPrice());
        System.out.println("Payments: " + loaded.getPayments().size());
        System.out.println("Deposit paid: " + loaded.getDepositPaid());
        System.out.println("Commission: " + loaded.getCommissionAmount());
        System.out.println("Cancel reason: " + loaded.getCancelReason());
    }
}
