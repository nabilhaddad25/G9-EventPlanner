package com.eventplanner.server;

import java.io.IOException;
import java.io.Serializable;
import java.sql.SQLException;
import java.util.Map;

import com.eventplanner.common.protocol.Message;
import com.eventplanner.common.protocol.MessageType;

import ocsf.server.ConnectionToClient;

/**
 * Request handlers of PB-05 (SUC-18): the list of vendors waiting for approval,
 * approving a vendor and rejecting a vendor. Each handler reads the request
 * payload, calls VendorController and sends the answer back to the client.
 */
public class VendorApprovalHandlers {
	private final VendorController vendorController = new VendorController();

	public void registerAll(Map<MessageType, RequestHandler> handlers) {
		handlers.put(MessageType.GET_PENDING_VENDORS, this::handleGetPendingVendors);
		handlers.put(MessageType.APPROVE_VENDOR, this::handleApproveVendor);
		handlers.put(MessageType.REJECT_VENDOR, this::handleRejectVendor);
	}

	// TODO after PB-03 (login): all three requests are allowed only for the system manager.
	// Check client.getInfo("user") here and answer Message.error(...) to anyone else.

	private void handleGetPendingVendors(Message message, ConnectionToClient client) {
		try {
			send(client, Message.vendorList(vendorController.getPendingVendors()));
		} catch (SQLException e) {
			send(client, Message.error("שגיאה בגישה למסד הנתונים"));
		}
	}

	private void handleApproveVendor(Message message, ConnectionToClient client) {
		try {
			Serializable payload = message.getPayload();
			if (!(payload instanceof Integer)) {
				send(client, Message.error("בקשה לא תקינה: חסר מספר ספק"));
				return;
			}
			int vendorId = (Integer) payload;
			boolean ok = vendorController.approveVendor(vendorId);
			if (!ok) {
				send(client, Message.error("אי אפשר לאשר את הספק: הוא כבר לא ממתין לאישור"));
				return;
			}
			send(client, new Message(MessageType.SUCCESS, vendorId, "הספק אושר"));
		} catch (SQLException e) {
			send(client, Message.error("שגיאה בגישה למסד הנתונים"));
		}
	}

	private void handleRejectVendor(Message message, ConnectionToClient client) {
		try {
			Serializable payload = message.getPayload();
			if (!(payload instanceof Integer)) {
				send(client, Message.error("בקשה לא תקינה: חסר מספר ספק"));
				return;
			}
			int vendorId = (Integer) payload;
			boolean ok = vendorController.rejectVendor(vendorId);
			if (!ok) {
				send(client, Message.error("אי אפשר לדחות את הספק: הוא כבר לא ממתין לאישור"));
				return;
			}
			send(client, new Message(MessageType.SUCCESS, vendorId, "הספק נדחה"));
		} catch (SQLException e) {
			send(client, Message.error("שגיאה בגישה למסד הנתונים"));
		}
	}

	private void send(ConnectionToClient client, Message message) {
		try {
			client.sendToClient(message);
			System.out.println("-> " + client + " " + message.getType());
		} catch (IOException e) {
			System.out.println("Could not send " + message.getType() + " to " + client + ": " + e.getMessage());
		}
	}
}
