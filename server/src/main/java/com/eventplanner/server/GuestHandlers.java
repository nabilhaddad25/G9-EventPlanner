package com.eventplanner.server;

import java.io.IOException;
import java.io.Serializable;
import java.sql.SQLException;
import java.util.Map;

import com.eventplanner.common.entity.Guest;
import com.eventplanner.common.entity.GuestPage;
import com.eventplanner.common.protocol.AddGuestRequest;
import com.eventplanner.common.protocol.AssignSeatRequest;
import com.eventplanner.common.protocol.GuestEntryRequest;
import com.eventplanner.common.protocol.GuestEventDetails;
import com.eventplanner.common.protocol.Message;
import com.eventplanner.common.protocol.MessageType;
import com.eventplanner.common.protocol.RemoveGuestRequest;
import com.eventplanner.common.protocol.RsvpRequest;
import com.eventplanner.common.protocol.TableRequest;

import ocsf.server.ConnectionToClient;

/**
 * Request handlers of PB-22 and PB-23 (SUC-23 to SUC-27). The guest's requests go
 * to GuestController and are answered with GUEST_EVENT; the customer's requests go
 * to GuestManagementController and are answered with GUEST_MANAGEMENT.
 * The methods that change data are synchronized, so two clients cannot take the
 * same last seat at a table.
 */
public class GuestHandlers {
	private static final String GUEST_ID = "guestId";

	private final GuestController guestController = new GuestController();
	private final GuestManagementController managementController = new GuestManagementController();

	public void registerAll(Map<MessageType, RequestHandler> handlers) {
		handlers.put(MessageType.GET_GUEST_EVENT, this::handleGetGuestEvent);
		handlers.put(MessageType.SUBMIT_RSVP, this::handleSubmitRsvp);

		handlers.put(MessageType.GET_GUEST_MANAGEMENT, this::handleGetGuestManagement);
		handlers.put(MessageType.SAVE_GUEST_PAGE, this::handleSaveGuestPage);
		handlers.put(MessageType.ADD_GUEST, this::handleAddGuest);
		handlers.put(MessageType.REMOVE_GUEST, this::handleRemoveGuest);
		handlers.put(MessageType.ADD_TABLE, this::handleAddTable);
		handlers.put(MessageType.REMOVE_TABLE, this::handleRemoveTable);
		handlers.put(MessageType.ASSIGN_SEAT, this::handleAssignSeat);
		handlers.put(MessageType.PUBLISH_SEATING, this::handlePublishSeating);
	}

	// ---------------------------------------------------------------- the guest

	private void handleGetGuestEvent(Message message, ConnectionToClient client) {
		try {
			Serializable payload = message.getPayload();
			if (!(payload instanceof GuestEntryRequest)) {
				send(client, Message.error("בקשה לא תקינה: חסרים קוד וטלפון"));
				return;
			}
			GuestEntryRequest request = (GuestEntryRequest) payload;
			Guest guest = guestController.findGuest(request.getLink(), request.getPhone());
			if (guest == null) {
				send(client, Message.error("הקוד או מספר הטלפון לא נכונים"));
				return;
			}
			client.setInfo(GUEST_ID, guest.getId());
			sendGuestEvent(client, guest.getId(), null);
		} catch (SQLException e) {
			send(client, Message.error("שגיאה בגישה למסד הנתונים"));
		}
	}

	private synchronized void handleSubmitRsvp(Message message, ConnectionToClient client) {
		try {
			Serializable payload = message.getPayload();
			if (!(payload instanceof RsvpRequest)) {
				send(client, Message.error("בקשה לא תקינה: חסרה התשובה להזמנה"));
				return;
			}
			if (!(client.getInfo(GUEST_ID) instanceof Integer)) {
				send(client, Message.error("קודם צריך להיכנס עם הקוד מההזמנה"));
				return;
			}
			int guestId = (Integer) client.getInfo(GUEST_ID);
			RsvpRequest request = (RsvpRequest) payload;
			boolean ok = guestController.submitRSVP(guestId, request.isAttending(), request.getCompanions());
			if (!ok) {
				send(client, Message.error("ההזמנה כבר לא קיימת"));
				return;
			}
			sendGuestEvent(client, guestId, "התשובה נשמרה");
		} catch (SQLException e) {
			send(client, Message.error("שגיאה בגישה למסד הנתונים"));
		} catch (IllegalArgumentException e) {
			send(client, Message.error(e.getMessage()));
		}
	}

	private void sendGuestEvent(ConnectionToClient client, int guestId, String text) throws SQLException {
		GuestEventDetails details = guestController.getEventDetailsForGuest(guestId);
		if (details == null) {
			send(client, Message.error("האירוע לא נמצא"));
		} else {
			send(client, new Message(MessageType.GUEST_EVENT, details, text));
		}
	}

	// ---------------------------------------------------------------- the customer

	// TODO after PB-03 (login) and PB-07 (events): only the customer who owns the event may send
	// these requests. Check client.getInfo("user") against the event's customer here.

	private void handleGetGuestManagement(Message message, ConnectionToClient client) {
		if (!(message.getPayload() instanceof Integer)) {
			send(client, Message.error("בקשה לא תקינה: חסר מספר אירוע"));
			return;
		}
		int eventId = (Integer) message.getPayload();
		runAndReply(client, eventId, null, () -> {
			// nothing to change, only send the current state
		});
	}

	private void handleSaveGuestPage(Message message, ConnectionToClient client) {
		if (!(message.getPayload() instanceof GuestPage)) {
			send(client, Message.error("בקשה לא תקינה: חסרים פרטי דף המוזמנים"));
			return;
		}
		GuestPage page = (GuestPage) message.getPayload();
		runAndReply(client, page.getEventId(), "דף המוזמנים נשמר", () -> managementController.saveGuestPage(page));
	}

	private void handleAddGuest(Message message, ConnectionToClient client) {
		if (!(message.getPayload() instanceof AddGuestRequest)) {
			send(client, Message.error("בקשה לא תקינה: חסרים פרטי המוזמן"));
			return;
		}
		AddGuestRequest request = (AddGuestRequest) message.getPayload();
		runAndReply(client, request.getEventId(), "המוזמן נוסף",
				() -> managementController.addGuest(request.getEventId(), request.getName(), request.getPhone()));
	}

	private void handleRemoveGuest(Message message, ConnectionToClient client) {
		if (!(message.getPayload() instanceof RemoveGuestRequest)) {
			send(client, Message.error("בקשה לא תקינה: חסר מספר מוזמן"));
			return;
		}
		RemoveGuestRequest request = (RemoveGuestRequest) message.getPayload();
		runAndReply(client, request.getEventId(), "המוזמן הוסר",
				() -> managementController.removeGuest(request.getEventId(), request.getGuestId()));
	}

	private void handleAddTable(Message message, ConnectionToClient client) {
		if (!(message.getPayload() instanceof TableRequest)) {
			send(client, Message.error("בקשה לא תקינה: חסרים פרטי השולחן"));
			return;
		}
		TableRequest request = (TableRequest) message.getPayload();
		runAndReply(client, request.getEventId(), "השולחן נוסף", () -> managementController
				.addTable(request.getEventId(), request.getTableNumber(), request.getSeats()));
	}

	private void handleRemoveTable(Message message, ConnectionToClient client) {
		if (!(message.getPayload() instanceof TableRequest)) {
			send(client, Message.error("בקשה לא תקינה: חסר מספר שולחן"));
			return;
		}
		TableRequest request = (TableRequest) message.getPayload();
		runAndReply(client, request.getEventId(), "השולחן נמחק",
				() -> managementController.removeTable(request.getEventId(), request.getTableNumber()));
	}

	private void handleAssignSeat(Message message, ConnectionToClient client) {
		if (!(message.getPayload() instanceof AssignSeatRequest)) {
			send(client, Message.error("בקשה לא תקינה: חסרים פרטי השיבוץ"));
			return;
		}
		AssignSeatRequest request = (AssignSeatRequest) message.getPayload();
		runAndReply(client, request.getEventId(), "השיבוץ עודכן", () -> managementController
				.assignSeat(request.getEventId(), request.getGuestId(), request.getTableNumber()));
	}

	private void handlePublishSeating(Message message, ConnectionToClient client) {
		if (!(message.getPayload() instanceof Integer)) {
			send(client, Message.error("בקשה לא תקינה: חסר מספר אירוע"));
			return;
		}
		int eventId = (Integer) message.getPayload();
		runAndReply(client, eventId, "סידור הישיבה פורסם למוזמנים",
				() -> managementController.publishSeating(eventId));
	}

	/** One change that the customer asked for. */
	private interface Action {
		void run() throws SQLException;
	}

	/** Runs the change and sends the event's new state, or the reason why it was refused. */
	private synchronized void runAndReply(ConnectionToClient client, int eventId, String text, Action action) {
		try {
			action.run();
			send(client, new Message(MessageType.GUEST_MANAGEMENT, managementController.getData(eventId), text));
		} catch (SQLException e) {
			send(client, Message.error("שגיאה בגישה למסד הנתונים"));
		} catch (IllegalArgumentException | IllegalStateException e) {
			send(client, Message.error(e.getMessage()));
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
