package com.eventplanner.client.boundary;

import java.io.IOException;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.TreeMap;

import com.eventplanner.client.control.EventPlannerClient;
import com.eventplanner.client.control.ServerResponseListener;
import com.eventplanner.common.entity.CancelReason;
import com.eventplanner.common.entity.CancellationPolicy;
import com.eventplanner.common.entity.ChatMessage;
import com.eventplanner.common.entity.Negotiation;
import com.eventplanner.common.entity.Order;
import com.eventplanner.common.entity.OrderStatus;
import com.eventplanner.common.entity.PriceQuote;
import com.eventplanner.common.entity.ServiceType;
import com.eventplanner.common.protocol.AcceptQuoteRequest;
import com.eventplanner.common.protocol.CancelOrderRequest;
import com.eventplanner.common.protocol.ChatMessageRequest;
import com.eventplanner.common.protocol.CloseOrderRequest;
import com.eventplanner.common.protocol.Message;
import com.eventplanner.common.protocol.MessageType;
import com.eventplanner.common.protocol.StartNegotiationRequest;
import com.eventplanner.common.protocol.SubmitQuoteRequest;

import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

public class NegotiationAndOrderUI implements ServerResponseListener {

	// temporary values until the login screen is ready:
	// Dana (customer 3), DJ Alon (vendor 10), Dana's event (event 5)
	private static final int CUSTOMER_ID = 3;
	private static final int VENDOR_ID = 10;
	private static final int EVENT_ID = 5;

	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

	// -1 means: nothing has been created yet
	private int currentNegotiationId = -1;
	private int currentOrderId = -1;
	// the whole order, needed to show the cancellation fee before cancelling
	private Order currentOrder;

	// ---------------------------------------------------------------- fields from
	// the FXML

	@FXML
	private Label negotiationInfoLabel;

	@FXML
	private ListView<String> chatList;

	@FXML
	private TextField messageField;

	@FXML
	private Label quoteInfoLabel;

	@FXML
	private ComboBox<ServiceType> serviceTypeBox;

	@FXML
	private DatePicker serviceDatePicker;

	@FXML
	private TextField startTimeField;

	@FXML
	private TextField endTimeField;

	@FXML
	private TextField priceField;

	@FXML
	private TextField discountField;

	@FXML
	private TextField depositField;

	@FXML
	private DatePicker depositDeadlinePicker;
	@FXML
	private TextField fee30DaysField;

	@FXML
	private TextField fee7DaysField;

	@FXML
	private TextField fee0DaysField;

	@FXML
	private Label orderInfoLabel;

	@FXML
	private ComboBox<CancelReason> cancelReasonBox;

	@FXML
	private Label statusLabel;

	// ---------------------------------------------------------------- start of the
	// screen

	/** Called by JavaFX after all the @FXML fields were filled. */
	@FXML
	private void initialize() {
		serviceTypeBox.getItems().setAll(ServiceType.values());
		serviceTypeBox.setConverter(new StringConverter<ServiceType>() {
			@Override
			public String toString(ServiceType type) {
				return type == null ? "" : type.getDisplayName();
			}

			@Override
			public ServiceType fromString(String text) {
				return null;
			}
		});

		cancelReasonBox.getItems().setAll(CancelReason.values());
		cancelReasonBox.setConverter(new StringConverter<CancelReason>() {
			@Override
			public String toString(CancelReason reason) {
				return reason == null ? "" : reason.getDisplayName();
			}

			@Override
			public CancelReason fromString(String text) {
				return null;
			}
		});

		EventPlannerClient.getInstance().addListener(this);
	}

	// ---------------------------------------------------------------- answers from
	// the server

	@Override
	public void onServerMessage(Message message) {
		switch (message.getType()) {
		case NEGOTIATION:
			if (message.getPayload() instanceof Negotiation negotiation) {
				showNegotiation(negotiation);
				showSuccess("המשא ומתן עודכן");
			}
			break;
		case ORDER:
			if (message.getPayload() instanceof Order order) {
				showOrder(order);
				showSuccess("ההזמנה עודכנה");
				// accepting a quote changes the negotiation too, so ask for its new state
				if (currentNegotiationId != -1) {
					send(MessageType.GET_NEGOTIATION, currentNegotiationId);
				}
			}
			break;
		case ERROR:
			showError(message.getText());
			break;
		default:
			// messages of other screens (for example VENDOR_LIST) are not for this screen
			break;
		}
	}

	@Override
	public void onConnectionLost(String reason) {
		showError(reason);
	}

	// ---------------------------------------------------------------- areas 1 + 2:
	// negotiation and chat

	@FXML
	private void onStartNegotiation() {
		if (currentNegotiationId != -1) {
			showError("כבר יש משא ומתן פתוח במסך הזה");
			return;
		}
		send(MessageType.START_NEGOTIATION, new StartNegotiationRequest(CUSTOMER_ID, VENDOR_ID, EVENT_ID));
	}

	@FXML
	private void onSendMessage() {
		if (currentNegotiationId == -1) {
			showError("קודם צריך להתחיל משא ומתן");
			return;
		}
		String content = messageField.getText().trim();
		if (content.isEmpty()) {
			showError("אי אפשר לשלוח הודעה ריקה");
			return;
		}
		if (send(MessageType.SEND_CHAT_MESSAGE, new ChatMessageRequest(currentNegotiationId, CUSTOMER_ID, content))) {
			messageField.clear();
		}
	}

	// ---------------------------------------------------------------- area 3:
	// price quote

	@FXML
	private void onSubmitQuote() {
		if (currentNegotiationId == -1) {
			showError("קודם צריך להתחיל משא ומתן");
			return;
		}
		ServiceType serviceType = serviceTypeBox.getValue();
		LocalDate serviceDate = serviceDatePicker.getValue();
		LocalDate depositDeadline = depositDeadlinePicker.getValue();
		if (serviceType == null || serviceDate == null || depositDeadline == null) {
			showError("צריך לבחור סוג שירות, תאריך שירות ותאריך אחרון למקדמה");
			return;
		}
		LocalTime startTime = readTime(startTimeField, "שעת ההתחלה");
		LocalTime endTime = readTime(endTimeField, "שעת הסיום");
		Double price = readNumber(priceField, "המחיר");
		Double discount = readNumber(discountField, "ההנחה");
		Double deposit = readNumber(depositField, "המקדמה");
		Double fee30 = readNumber(fee30DaysField, "דמי ביטול 30+ יום");          
		Double fee7 = readNumber(fee7DaysField, "דמי ביטול 7–29 יום");           
		Double fee0 = readNumber(fee0DaysField, "דמי ביטול פחות מ-7 ימים");      
		if (startTime == null || endTime == null || price == null || discount == null || deposit == null
				|| fee30 == null || fee7 == null || fee0 == null) {                 
			return; // readTime / readNumber already showed the error
		}
		TreeMap<Integer,Double> fees=new TreeMap<>();
		fees.put(0,fee0);
		fees.put(7,fee7);
		fees.put(30, fee30);
		CancellationPolicy policy= new CancellationPolicy(fees);
		// id and version are 0: the server gives the quote its number and version
		PriceQuote quote = new PriceQuote(0, 0, serviceType, serviceDate, startTime, endTime, price, discount, deposit,
				depositDeadline, policy);
		send(MessageType.SUBMIT_QUOTE, new SubmitQuoteRequest(currentNegotiationId, quote));
	}

	@FXML
	private void onAcceptQuote() {
		if (currentNegotiationId == -1) {
			showError("קודם צריך להתחיל משא ומתן");
			return;
		}
		send(MessageType.ACCEPT_QUOTE, new AcceptQuoteRequest(currentNegotiationId, CUSTOMER_ID));
	}

	@FXML
	private void onEndNegotiation() {
		if (currentNegotiationId == -1) {
			showError("קודם צריך להתחיל משא ומתן");
			return;
		}
		send(MessageType.END_NEGOTIATION, currentNegotiationId);
	}

	// ---------------------------------------------------------------- area 4:
	// order

	@FXML
	private void onCloseOrder() {
		if (currentOrderId == -1) {
			showError("עדיין אין הזמנה. קודם צריך לקבל הצעת מחיר");
			return;
		}
		send(MessageType.CLOSE_ORDER, new CloseOrderRequest(currentOrderId, true));
	}

	@FXML
	private void onCancelOrder() {
		if (currentOrder == null) {
			showError("עדיין אין הזמנה לבטל");
			return;
		}
		if (currentOrder.getStatus() != OrderStatus.CLOSED) {
			showError("אפשר לבטל רק הזמנה סגורה");
			return;
		}
		if (!currentOrder.isFutureService()) {
			showError("אי אפשר לבטל: מועד השירות כבר הגיע");
			return;
		}
		CancelReason reason = cancelReasonBox.getValue();
		if (reason == null) {
			showError("צריך לבחור סיבת ביטול");
			return;
		}
		// SUC-13 steps 3-4: show the fee and the refund, and cancel only after the customer confirms
		boolean confirmed = Dialogs.confirm("ביטול הזמנה מס' " + currentOrder.getId(),
				cancelSummary(currentOrder, reason), "ביטול ההזמנה", "השארת ההזמנה");
		if (!confirmed) {
			showInfo("ההזמנה לא בוטלה ונשארה סגורה");
			return;
		}
		send(MessageType.CANCEL_ORDER, new CancelOrderRequest(currentOrder.getId(), reason));
	}

	/** The numbers the customer sees before confirming a cancellation (SUC-13 step 3). */
	private String cancelSummary(Order order, CancelReason reason) {
		PriceQuote quote = order.getQuote();
		long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), quote.getServiceDate());
		double fee = 0;
		if (reason != CancelReason.VENDOR_BLOCKED && quote.getCancellationPolicy() != null) {
			fee = quote.getCancellationPolicy().calculateFee(quote.getFinalPrice(), (int) daysLeft);
		}
		double paid = order.getDepositPaid();
		double difference = paid - fee;
		String text = "נשארו " + daysLeft + " ימים עד מועד השירות.\n"
				+ "דמי ביטול: " + money(fee) + "\n"
				+ "שולם עד עכשיו: " + money(paid) + "\n";
		if (difference > 0) {
			text += "יוחזר ללקוח: " + money(difference);
		} else if (difference < 0) {
			text += "הלקוח ישלם עוד: " + money(-difference);
		} else {
			text += "אין החזר ואין תשלום נוסף";
		}
		return text;
	}

	@FXML
	private void onMarkProvided() {
		if (currentOrderId == -1) {
			showError("עדיין אין הזמנה");
			return;
		}
		send(MessageType.MARK_SERVICE_PROVIDED, currentOrderId);
	}

	@FXML
	private void onReportNotProvided() {
		if (currentOrderId == -1) {
			showError("עדיין אין הזמנה");
			return;
		}
		send(MessageType.REPORT_SERVICE_NOT_PROVIDED, currentOrderId);
	}

	@FXML
	private void onBack() {
		// stop listening before the screen is replaced, so answers do not reach a
		// closed screen
		EventPlannerClient.getInstance().removeListener(this);
		SceneNavigator.showVendorManagementScreen();
	}

	// ---------------------------------------------------------------- showing what
	// the server sent

	private void showNegotiation(Negotiation negotiation) {
		currentNegotiationId = negotiation.getId();
		negotiationInfoLabel.setText("משא ומתן מס' " + negotiation.getId() + " · ספק " + negotiation.getVendorId()
				+ " · אירוע " + negotiation.getEventId() + " · סטטוס: " + negotiation.getStatus().getDisplayName());

		chatList.getItems().clear();
		for (ChatMessage chatMessage : negotiation.getMessages()) {
			String sender = chatMessage.getSenderId() == CUSTOMER_ID ? "לקוח" : "ספק";
			chatList.getItems().add(sender + ": " + chatMessage.getContent());
		}

		PriceQuote quote = negotiation.getLatestQuote();
		if (quote == null) {
			quoteInfoLabel.setText("עדיין לא הוגשה הצעה");
		} else {
			quoteInfoLabel.setText("הצעה גרסה " + quote.getVersion() + " · " + quote.getServiceType().getDisplayName()
					+ " · " + quote.getServiceDate().format(DATE_FORMAT) + ", " + quote.getStartTime() + "–"
					+ quote.getEndTime() + "\nמחיר " + money(quote.getPrice()) + " · הנחה " + quote.getDiscountPercent()
					+ "%" + " · מחיר סופי " + money(quote.getFinalPrice()) + "\nמקדמה "
					+ money(quote.getDepositAmount()) + " עד " + quote.getDepositDeadline().format(DATE_FORMAT));
		}
	}

	private void showOrder(Order order) {
		currentOrderId = order.getId();
		currentOrder = order;
		String text = "הזמנה מס' " + order.getId() + " · סטטוס: " + order.getStatus().getDisplayName()
				+ "\nסך הכול שולם: " + money(order.getDepositPaid());
		if (order.getCancelReason() != null) {
			text += "\nסיבת ביטול: " + order.getCancelReason().getDisplayName() + " · דמי ביטול: "
					+ money(order.getCancellationFee());
		}
		orderInfoLabel.setText(text);
	}

	// ---------------------------------------------------------------- helpers

	/**
	 * Wraps the payload in a message and sends it. Returns false if the server
	 * could not be reached.
	 */
	private boolean send(MessageType type, Serializable payload) {
		try {
			EventPlannerClient.getInstance().sendRequest(new Message(type, payload, null));
			showInfo("הבקשה נשלחה לשרת...");
			return true;
		} catch (IOException e) {
			showError("השליחה לשרת נכשלה: " + e.getMessage());
			return false;
		}
	}

	/** Reads a number from a text field, or shows an error and returns null. */
	private Double readNumber(TextField field, String name) {
		try {
			return Double.parseDouble(field.getText().trim());
		} catch (NumberFormatException e) {
			showError("צריך לכתוב מספר בשדה של " + name);
			return null;
		}
	}

	/**
	 * Reads a time like 20:00 from a text field, or shows an error and returns
	 * null.
	 */
	private LocalTime readTime(TextField field, String name) {
		try {
			return LocalTime.parse(field.getText().trim());
		} catch (DateTimeParseException e) {
			showError("צריך לכתוב את " + name + " בצורה 20:00");
			return null;
		}
	}

	private String money(double amount) {
		return String.format("%.0f ש\"ח", amount);
	}

	private void showInfo(String text) {
		statusLabel.getStyleClass().setAll("status-info");
		statusLabel.setText(text);
	}

	private void showSuccess(String text) {
		statusLabel.getStyleClass().setAll("status-success");
		statusLabel.setText(text);
	}

	private void showError(String text) {
		statusLabel.getStyleClass().setAll("status-error");
		statusLabel.setText(text);
	}
}
