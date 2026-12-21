package com.eventplanner.server;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Background thread that runs once an hour while the server is up and
 * expires orders whose deposit deadline has passed (Req 6.8).
 */
public class OrderStatusScheduler {
	private final OrderController orderController = new OrderController();
	private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();

	public void start() {
		executor.scheduleAtFixedRate(this::runChecks, 0, 1, TimeUnit.HOURS);
	}

	public void stop() {
		executor.shutdown();
	}

	private void runChecks() {
		try {
			orderController.expireUnpaidOrders();
		} catch (Exception e) {
			System.err.println("OrderStatusScheduler: " + e.getMessage());
		}
	}
}
