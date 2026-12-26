package com.eventplanner.client.boundary;

import java.io.IOException;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import com.eventplanner.client.control.EventPlannerClient;
import com.eventplanner.client.control.ServerResponseListener;
import com.eventplanner.common.entity.Guest;
import com.eventplanner.common.entity.RsvpStatus;
import com.eventplanner.common.protocol.GuestEntryRequest;
import com.eventplanner.common.protocol.GuestEventDetails;
import com.eventplanner.common.protocol.Message;
import com.eventplanner.common.protocol.MessageType;
import com.eventplanner.common.protocol.RsvpRequest;

import javafx.fxml.FXML;
import javafx.geometry.NodeOrientation;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Boundary: the guest's screen (PB-22, PB-23). A guest enters with the code from
 * the invitation and a phone number, sees the event (SUC-25), confirms or
 * declines (SUC-26) and sees the table after the seating was published (SUC-27).
 */
public class GuestPortalUI implements ServerResponseListener {

	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

	@FXML
	private TextField codeField;

	@FXML
	private TextField phoneField;

	@FXML
	private VBox eventBox;

	@FXML
	private Label titleLabel;

	@FXML
	private Label welcomeLabel;

	@FXML
	private Label dateLabel;

	@FXML
	private Label timeLabel;

	@FXML
	private Label locationLabel;

	@FXML
	private Label seatLabel;

	@FXML
	private Label answerLabel;

	@FXML
	private RadioButton attendingButton;

	@FXML
	private RadioButton notAttendingButton;

	@FXML
	private HBox companionsBox;

	@FXML
	private Spinner<Integer> companionsSpinner;

	@FXML
	private Label statusLabel;

	// ---------------------------------------------------------------- start of the screen

	/** Called by JavaFX after all the @FXML fields were filled. */
	@FXML
	private void initialize() {
		// codes and phone numbers are read from left to right
		codeField.setNodeOrientation(NodeOrientation.LEFT_TO_RIGHT);
		phoneField.setNodeOrientation(NodeOrientation.LEFT_TO_RIGHT);
		companionsSpinner.setValueFactory(
				new SpinnerValueFactory.IntegerSpinnerValueFactory(0, Guest.MAX_COMPANIONS, 0));
		// companions make sense only for a guest who comes
		companionsSpinner.disableProperty().bind(attendingButton.selectedProperty().not());
		eventBox.setVisible(false);

		EventPlannerClient.getInstance().addListener(this);
	}

	// ---------------------------------------------------------------- answers from the server

	@Override
	public void onServerMessage(Message message) {
		switch (message.getType()) {
		case GUEST_EVENT:
			if (message.getPayload() instanceof GuestEventDetails details) {
				showEvent(details);
				showSuccess(message.getText() == null ? "" : message.getText());
			}
			break;
		case ERROR:
			showError(message.getText());
			break;
		default:
			// messages of other screens are not for this screen
			break;
		}
	}

	@Override
	public void onConnectionLost(String reason) {
		showError(reason);
	}

	// ---------------------------------------------------------------- user actions

	@FXML
	private void onEnter() {
		String code = codeField.getText().trim();
		String phone = phoneField.getText().trim();
		if (code.isEmpty() || phone.isEmpty()) {
			showError("צריך לכתוב את הקוד מההזמנה ואת מספר הטלפון");
			return;
		}
		eventBox.setVisible(false);
		send(MessageType.GET_GUEST_EVENT, new GuestEntryRequest(code, phone));
	}

	@FXML
	private void onSubmitRsvp() {
		if (!attendingButton.isSelected() && !notAttendingButton.isSelected()) {
			showError("צריך לבחור: מגיעים או לא מגיעים");
			return;
		}
		boolean attending = attendingButton.isSelected();
		int companions = attending && companionsBox.isVisible() ? companionsSpinner.getValue() : 0;
		send(MessageType.SUBMIT_RSVP, new RsvpRequest(attending, companions));
	}

	@FXML
	private void onBack() {
		// stop listening before the screen is replaced, so answers do not reach a closed screen
		EventPlannerClient.getInstance().removeListener(this);
		SceneNavigator.showVendorManagementScreen();
	}

	// ---------------------------------------------------------------- showing what the server sent

	private void showEvent(GuestEventDetails details) {
		Guest guest = details.getGuest();
		titleLabel.setText(details.getTitle());
		String welcome = "שלום " + guest.getName();
		if (!details.getWelcomeText().isEmpty()) {
			welcome += "\n" + details.getWelcomeText();
		}
		welcomeLabel.setText(welcome);
		dateLabel.setText(dateText(details.getFromDate(), details.getToDate()));
		timeLabel.setText(details.getStartTime() == null ? "יפורסם בהמשך" : details.getStartTime().toString());
		locationLabel.setText(details.getLocation() == null ? "יפורסם בהמשך" : details.getLocation());
		seatLabel.setText(details.getSeat());

		String answer = guest.getRsvp().getDisplayName();
		if (guest.getCompanions() > 0) {
			answer += " · מלווים: " + guest.getCompanions();
		}
		answerLabel.setText(answer);

		attendingButton.setSelected(guest.getRsvp() == RsvpStatus.ATTENDING);
		notAttendingButton.setSelected(guest.getRsvp() == RsvpStatus.NOT_ATTENDING);
		companionsSpinner.getValueFactory().setValue(guest.getCompanions());
		companionsBox.setVisible(details.isCompanionsAllowed());
		companionsBox.setManaged(details.isCompanionsAllowed());
		eventBox.setVisible(true);
	}

	private String dateText(LocalDate from, LocalDate to) {
		if (from == null) {
			return "יפורסם בהמשך";
		}
		if (to == null || to.equals(from)) {
			return from.format(DATE_FORMAT);
		}
		return "בין " + from.format(DATE_FORMAT) + " ל-" + to.format(DATE_FORMAT);
	}

	// ---------------------------------------------------------------- helpers

	private void send(MessageType type, Serializable payload) {
		try {
			EventPlannerClient.getInstance().sendRequest(new Message(type, payload, null));
			showInfo("הבקשה נשלחה לשרת...");
		} catch (IOException e) {
			showError("השליחה לשרת נכשלה: " + e.getMessage());
		}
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
