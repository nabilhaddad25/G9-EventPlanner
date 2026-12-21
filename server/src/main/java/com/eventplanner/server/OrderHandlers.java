package com.eventplanner.server;

import java.io.IOException;
import java.io.Serializable;
import java.sql.SQLException;
import java.util.Map;

import com.eventplanner.common.entity.CancelReason;
import com.eventplanner.common.entity.Negotiation;
import com.eventplanner.common.entity.Order;
import com.eventplanner.common.entity.PriceQuote;
import com.eventplanner.common.protocol.AcceptQuoteRequest;
import com.eventplanner.common.protocol.CancelOrderRequest;
import com.eventplanner.common.protocol.ChatMessageRequest;
import com.eventplanner.common.protocol.CloseOrderRequest;
import com.eventplanner.common.protocol.Message;
import com.eventplanner.common.protocol.MessageType;
import com.eventplanner.common.protocol.StartNegotiationRequest;
import com.eventplanner.common.protocol.SubmitQuoteRequest;

import ocsf.server.ConnectionToClient;

/**
 * Request handlers of chapter 6 (SUC-10, SUC-11, SUC-13): negotiations,
 * orders and cancellations. Each handler reads the request payload, calls
 * NegotiationController or OrderController, and sends the updated
 * Negotiation or Order back to the client. registerAll adds all of them
 * to the server's handler map.
 */
public class OrderHandlers {
	private final OrderController orderController = new OrderController();
	private final NegotiationController negotiationController = new NegotiationController();
	private final NegotiationRepository negotiationRepo = new NegotiationRepository();
	private final OrderRepository orderRepo = new OrderRepository();

	public void registerAll(Map<MessageType, RequestHandler> handlers) {
		handlers.put(MessageType.GET_ORDER, this::handleGetOrder);
		handlers.put(MessageType.GET_NEGOTIATION, this::handleGetNegotiation);
		handlers.put(MessageType.END_NEGOTIATION, this::handleEndNegotiation);
		handlers.put(MessageType.MARK_SERVICE_PROVIDED, this::handleMarkServiceProvided);
		handlers.put(MessageType.REPORT_SERVICE_NOT_PROVIDED, this::handleReportServiceNotProvided);
		handlers.put(MessageType.START_NEGOTIATION, this::handleStartNegotiation);
		handlers.put(MessageType.SEND_CHAT_MESSAGE, this::handleSendChatMessage);
		handlers.put(MessageType.SUBMIT_QUOTE, this::handleSubmitQuote);
		handlers.put(MessageType.ACCEPT_QUOTE, this::handleAcceptQuote);
		handlers.put(MessageType.CLOSE_ORDER, this::handleCloseOrder);
		handlers.put(MessageType.CANCEL_ORDER, this::handleCancelOrder);

	}

	private void send(ConnectionToClient client, Message message) {
		try {
			client.sendToClient(message);
			System.out.println("-> " + client + " " + message.getType());
		} catch (IOException e) {
			System.out.println("Could not send " + message.getType() + " to " + client + ": " + e.getMessage());
		}
	}

	private void handleGetOrder(Message message, ConnectionToClient client) {
		try {
			Serializable payload = message.getPayload();
			if (!(payload instanceof Integer)) {
				send(client, Message.error("בקשה לא תקינה: חסר מספר הזמנה"));
				return;
			}
			int orderId = (Integer) payload;

			Order order = orderRepo.findById(orderId);
			if (order == null) {
				send(client, Message.error("ההזמנה לא נמצאה"));
			} else {
				send(client, new Message(MessageType.ORDER, order, null));
			}
		} catch (SQLException e) {
			send(client, Message.error("שגיאה בגישה למסד הנתונים"));
		}
	}

	private void handleGetNegotiation(Message message, ConnectionToClient client) {
		try {
			Serializable payload = message.getPayload();
			if (!(payload instanceof Integer)) {
				send(client, Message.error("בקשה לא תקינה: חסר מספר משא ומתן"));
				return;
			}
			int negotiationId = (Integer) payload;

			Negotiation negotiation = negotiationRepo.findById(negotiationId);
			if (negotiation == null) {
				send(client, Message.error("המשא ומתן לא נמצא"));
			} else {
				send(client, new Message(MessageType.NEGOTIATION, negotiation, null));
			}
		} catch (SQLException e) {
			send(client, Message.error("שגיאה בגישה למסד הנתונים"));
		}
	}

	private void handleEndNegotiation(Message message, ConnectionToClient client) {
		try {
			Serializable payload = message.getPayload();
			if (!(payload instanceof Integer)) {
				send(client, Message.error("בקשה לא תקינה: חסר מספר משא ומתן"));
				return;
			}
			int negotiationId = (Integer) payload;

			boolean ok = negotiationController.rejectQuoteOrEndNegotiation(negotiationId);
			if (!ok) {
				send(client, Message.error("אי אפשר לסיים את המשא ומתן"));
				return;
			}

			Negotiation negotiation = negotiationRepo.findById(negotiationId);
			send(client, new Message(MessageType.NEGOTIATION, negotiation, null));
		} catch (SQLException e) {
			send(client, Message.error("שגיאה בגישה למסד הנתונים"));
		}
	}

	private void handleMarkServiceProvided(Message message, ConnectionToClient client) {
		try {
			Serializable payload = message.getPayload();
			if (!(payload instanceof Integer)) {
				send(client, Message.error("בקשה לא תקינה : חסר מספר הזמנה"));
				return;
			}
			int orderId = (Integer) payload;
			boolean ok = orderController.markServiceAsProvided(orderId);
			if (!ok) {
				send(client, Message.error("אי אפשר לסמן שהשירות סופק"));
				return;
			}
			Order order = orderRepo.findById(orderId);
			send(client, new Message(MessageType.ORDER, order, null));
		} catch (SQLException e) {
			send(client, Message.error("שגיאה בגישה למסד הנתונים"));
		}
	}

	private void handleReportServiceNotProvided(Message message, ConnectionToClient client) {
		try {
			Serializable payload = message.getPayload();
			if (!(payload instanceof Integer)) {
				send(client, Message.error("בקשה לא תקינה : חסר מספר הזמנה"));
				return;
			}
			int orderId = (Integer) payload;
			boolean ok = orderController.reportServiceNotProvided(orderId);
			if (!ok) {
				send(client, Message.error("אי אפשר לדווח שהשירות לא סופק"));
				return;
			}
			Order order = orderRepo.findById(orderId);
			send(client, new Message(MessageType.ORDER, order, null));
		} catch (SQLException e) {
			send(client, Message.error("שגיאה בגישה למסד הנתונים"));
		}
	}

	private void handleStartNegotiation(Message message, ConnectionToClient client) {
		try {
			Serializable payload = message.getPayload();
			if (!(payload instanceof StartNegotiationRequest)) {
				send(client, Message.error("בקשה לא תקינה: חסרים פרטי המשא ומתן"));
				return;
			}
			StartNegotiationRequest request = (StartNegotiationRequest) payload;
			int customerId = request.getCustomerId();
			int vendorId = request.getVendorId();
			int eventId = request.getEventId();
			int negotiationId = negotiationController.startNegotiation(customerId, vendorId, eventId);
			Negotiation negotiation = negotiationRepo.findById(negotiationId);
			send(client, new Message(MessageType.NEGOTIATION, negotiation, null));
		} catch (SQLException e) {
			send(client, Message.error("שגיאה בגישה למסד הנתונים"));
		}
	}

	private void handleSendChatMessage(Message message, ConnectionToClient client) {
		try {
			Serializable payload = message.getPayload();
			if (!(payload instanceof ChatMessageRequest)) {
				send(client, Message.error("בקשה לא תקינה: חסרים פרטי ההודעה"));
				return;
			}
			ChatMessageRequest request = (ChatMessageRequest) payload;
			int negotiationId = request.getNegotiationId();
			int senderId = request.getSenderId();
			String content = request.getContent();

			boolean ok = negotiationController.sendChatMessage(negotiationId, senderId, content);
			if (!ok) {
				send(client, Message.error("אי אפשר לשלוח את ההודעה"));
				return;
			}

			Negotiation negotiation = negotiationRepo.findById(negotiationId);
			send(client, new Message(MessageType.NEGOTIATION, negotiation, null));
		} catch (SQLException e) {
			send(client, Message.error("שגיאה בגישה למסד הנתונים"));
		}
	}

	private void handleSubmitQuote(Message message, ConnectionToClient client) {
		try {
			Serializable payload = message.getPayload();
			if (!(payload instanceof SubmitQuoteRequest)) {
				send(client, Message.error("בקשה לא תקינה : חסרים פרטי הצעת המחיר"));
				return;
			}
			SubmitQuoteRequest request = (SubmitQuoteRequest) payload;
			int negotiationId = request.getNegotiationId();
			PriceQuote quote = request.getQuote();
			boolean ok = negotiationController.submitQuote(negotiationId, quote);
			if (!ok) {
				send(client, Message.error("אי אפשר להגיש את הצעת המחיר"));
				return;
			}
			Negotiation negotiation = negotiationRepo.findById(negotiationId);
			send(client, new Message(MessageType.NEGOTIATION, negotiation, null));
		} catch (SQLException e) {
			send(client, Message.error("שגיאה בגישה למסד הנתונים"));
		}
	}

	private void handleAcceptQuote(Message message, ConnectionToClient client) {
		try {
			Serializable payload = message.getPayload();
			if (!(payload instanceof AcceptQuoteRequest)) {
				send(client, Message.error("בקשה לא תקינה : חסרים פרטים של הצעה"));
				return;
			}
			AcceptQuoteRequest request = (AcceptQuoteRequest) payload;
			int customerId = request.getCustomerId();
			int negotiationId = request.getNegotiationId();
			int orderId = orderController.acceptQuote(negotiationId, customerId);
			if (orderId == -1) {
				send(client, Message.error("אי אפשר לקבל את ההצעה"));
				return;
			}
			Order order = orderRepo.findById(orderId);
			send(client, new Message(MessageType.ORDER, order, null));
		} catch (SQLException e) {
			send(client, Message.error("שגיאה בגישה למסד הנתונים"));
		}

	}

	private void handleCloseOrder(Message message, ConnectionToClient client) {
		try {
			Serializable payload = message.getPayload();
			if (!(payload instanceof CloseOrderRequest)) {
				send(client, Message.error("בקשה לא תקינה: חסרים פרטי סגירת ההזמנה"));
				return;
			}
			CloseOrderRequest request = (CloseOrderRequest) payload;
			int orderId = request.getOrderId();
			boolean payDeposit = request.getPayDeposit();

			boolean ok = orderController.closeOrder(orderId, payDeposit);
			if (!ok) {
				send(client, Message.error("אי אפשר לסגור את ההזמנה"));
				return;
			}

			Order order = orderRepo.findById(orderId);
			send(client, new Message(MessageType.ORDER, order, null));
		} catch (SQLException e) {
			send(client, Message.error("שגיאה בגישה למסד הנתונים"));
		}
	}

	private void handleCancelOrder(Message message, ConnectionToClient client) {
		try {
			Serializable payload = message.getPayload();
			if (!(payload instanceof CancelOrderRequest)) {
				send(client, Message.error("בקשה לא תקינה: חסרים פרטי ביטול ההזמנה"));
				return;
			}
			CancelOrderRequest request = (CancelOrderRequest) payload;
			int orderId = request.getOrderId();
			CancelReason reason = request.getReason();
			if (reason == null) {
				send(client, Message.error("בקשה לא תקינה: חסרה סיבת הביטול"));
				return;
			}

			orderController.cancelOrder(orderId, reason);

			Order order = orderRepo.findById(orderId);
			send(client, new Message(MessageType.ORDER, order, null));
		} catch (SQLException e) {
			send(client, Message.error("שגיאה בגישה למסד הנתונים"));
		} catch (IllegalArgumentException | IllegalStateException e) {
			send(client, Message.error("אי אפשר לבטל את ההזמנה"));
		}
	}

}
