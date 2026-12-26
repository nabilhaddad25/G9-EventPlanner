package com.eventplanner.client.boundary;

import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import com.eventplanner.client.control.EventPlannerClient;
import com.eventplanner.client.control.ServerResponseListener;
import com.eventplanner.common.entity.Guest;
import com.eventplanner.common.entity.GuestPage;
import com.eventplanner.common.entity.RsvpStatus;
import com.eventplanner.common.entity.SeatingPlan;
import com.eventplanner.common.entity.Table;
import com.eventplanner.common.protocol.AddGuestRequest;
import com.eventplanner.common.protocol.AssignSeatRequest;
import com.eventplanner.common.protocol.GuestManagementData;
import com.eventplanner.common.protocol.Message;
import com.eventplanner.common.protocol.MessageType;
import com.eventplanner.common.protocol.RemoveGuestRequest;
import com.eventplanner.common.protocol.TableRequest;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.geometry.NodeOrientation;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;

/**
 * Boundary: the customer's screen for the guest page and the guest list (SUC-23)
 * and for the seating plan (SUC-24). Every change is sent to the server, and the
 * screen shows the state that the server sends back.
 */
public class GuestManagementUI implements ServerResponseListener {

	// temporary value until the event screen is ready: Dana's event, as in NegotiationAndOrderUI
	private static final int EVENT_ID = 5;

	private SeatingPlan seatingPlan = new SeatingPlan(EVENT_ID);
	// true after a change of the settings that was not saved yet, so an answer does not erase it
	private boolean pageEdited = false;
	private boolean showingPage = false;

	@FXML
	private Label codeLabel;

	@FXML
	private TextField welcomeField;

	@FXML
	private CheckBox showLocationBox;

	@FXML
	private CheckBox showTimeBox;

	@FXML
	private CheckBox companionsBox;

	@FXML
	private TextField guestNameField;

	@FXML
	private TextField guestPhoneField;

	@FXML
	private TableView<Guest> guestTable;

	@FXML
	private TableColumn<Guest, String> nameColumn;

	@FXML
	private TableColumn<Guest, String> phoneColumn;

	@FXML
	private TableColumn<Guest, String> rsvpColumn;

	@FXML
	private TableColumn<Guest, String> companionsColumn;

	@FXML
	private TableColumn<Guest, String> tableColumn;

	@FXML
	private Label summaryLabel;

	@FXML
	private TextField tableNumberField;

	@FXML
	private TextField tableSeatsField;

	@FXML
	private ListView<Table> tableList;

	@FXML
	private Label publishedLabel;

	@FXML
	private Label statusLabel;

	// ---------------------------------------------------------------- start of the screen

	/** Called by JavaFX after all the @FXML fields were filled. */
	@FXML
	private void initialize() {
		guestPhoneField.setNodeOrientation(NodeOrientation.LEFT_TO_RIGHT); // as phone numbers are read
		nameColumn.setCellValueFactory(row -> new ReadOnlyStringWrapper(row.getValue().getName()));
		phoneColumn.setCellValueFactory(row -> new ReadOnlyStringWrapper(row.getValue().getPhone()));
		rsvpColumn.setCellValueFactory(row -> new ReadOnlyStringWrapper(row.getValue().getRsvp().getDisplayName()));
		companionsColumn.setCellValueFactory(
				row -> new ReadOnlyStringWrapper(String.valueOf(row.getValue().getCompanions())));
		tableColumn.setCellValueFactory(row -> new ReadOnlyStringWrapper(tableText(row.getValue())));
		guestTable.setPlaceholder(new Label("עדיין אין מוזמנים"));
		tableList.setPlaceholder(new Label("עדיין אין שולחנות"));
		tableList.setCellFactory(list -> new ListCell<Table>() {
			@Override
			protected void updateItem(Table table, boolean empty) {
				super.updateItem(table, empty);
				setText(empty || table == null ? null : describeTable(table));
			}
		});

		welcomeField.textProperty().addListener((observable, before, after) -> markPageEdited());
		showLocationBox.selectedProperty().addListener((observable, before, after) -> markPageEdited());
		showTimeBox.selectedProperty().addListener((observable, before, after) -> markPageEdited());
		companionsBox.selectedProperty().addListener((observable, before, after) -> markPageEdited());

		EventPlannerClient.getInstance().addListener(this);
		send(MessageType.GET_GUEST_MANAGEMENT, EVENT_ID);
	}

	private void markPageEdited() {
		if (!showingPage) {
			pageEdited = true;
		}
	}

	// ---------------------------------------------------------------- answers from the server

	@Override
	public void onServerMessage(Message message) {
		switch (message.getType()) {
		case GUEST_MANAGEMENT:
			if (message.getPayload() instanceof GuestManagementData data) {
				showData(data);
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

	// ---------------------------------------------------------------- guest page (SUC-23)

	@FXML
	private void onSavePage() {
		GuestPage page = new GuestPage(EVENT_ID, null, welcomeField.getText().trim(), showLocationBox.isSelected(),
				showTimeBox.isSelected(), companionsBox.isSelected());
		if (send(MessageType.SAVE_GUEST_PAGE, page)) {
			pageEdited = false;
		}
	}

	@FXML
	private void onCopyCode() {
		ClipboardContent content = new ClipboardContent();
		content.putString(codeLabel.getText());
		Clipboard.getSystemClipboard().setContent(content);
		showInfo("הקוד הועתק");
	}

	@FXML
	private void onAddGuest() {
		if (send(MessageType.ADD_GUEST,
				new AddGuestRequest(EVENT_ID, guestNameField.getText().trim(), guestPhoneField.getText().trim()))) {
			guestNameField.requestFocus();
		}
	}

	@FXML
	private void onRemoveGuest() {
		Guest guest = selectedGuest();
		if (guest == null) {
			return;
		}
		boolean confirmed = Dialogs.confirm("הסרת מוזמן", "להסיר את " + guest.getName() + " מרשימת המוזמנים?",
				"הסרה", "חזרה");
		if (confirmed) {
			send(MessageType.REMOVE_GUEST, new RemoveGuestRequest(EVENT_ID, guest.getId()));
		}
	}

	@FXML
	private void onRefresh() {
		send(MessageType.GET_GUEST_MANAGEMENT, EVENT_ID);
	}

	// ---------------------------------------------------------------- seating plan (SUC-24)

	@FXML
	private void onAddTable() {
		Integer number = readNumber(tableNumberField, "מספר השולחן");
		if (number == null) {
			return;
		}
		Integer seats = readNumber(tableSeatsField, "מספר המקומות");
		if (seats == null) {
			return;
		}
		send(MessageType.ADD_TABLE, new TableRequest(EVENT_ID, number, seats));
	}

	@FXML
	private void onRemoveTable() {
		Table table = selectedTable();
		if (table == null) {
			return;
		}
		boolean confirmed = Dialogs.confirm("מחיקת שולחן",
				"למחוק את שולחן " + table.getNumber() + "? המוזמנים שיושבים בו יישארו ברשימה בלי שולחן.", "מחיקה",
				"חזרה");
		if (confirmed) {
			send(MessageType.REMOVE_TABLE, new TableRequest(EVENT_ID, table.getNumber(), 0));
		}
	}

	@FXML
	private void onAssignSeat() {
		Guest guest = selectedGuest();
		if (guest == null) {
			return;
		}
		Table table = selectedTable();
		if (table == null) {
			return;
		}
		send(MessageType.ASSIGN_SEAT, new AssignSeatRequest(EVENT_ID, guest.getId(), table.getNumber()));
	}

	@FXML
	private void onUnassignSeat() {
		Guest guest = selectedGuest();
		if (guest != null) {
			send(MessageType.ASSIGN_SEAT, new AssignSeatRequest(EVENT_ID, guest.getId(), 0));
		}
	}

	@FXML
	private void onPublish() {
		send(MessageType.PUBLISH_SEATING, EVENT_ID);
	}

	@FXML
	private void onBack() {
		// stop listening before the screen is replaced, so answers do not reach a closed screen
		EventPlannerClient.getInstance().removeListener(this);
		SceneNavigator.showVendorManagementScreen();
	}

	// ---------------------------------------------------------------- showing what the server sent

	private void showData(GuestManagementData data) {
		// remember what was selected, because the lists are filled again
		Guest guestBefore = guestTable.getSelectionModel().getSelectedItem();
		Table tableBefore = tableList.getSelectionModel().getSelectedItem();
		seatingPlan = data.getSeatingPlan();
		showPage(data.getGuestPage());

		if (data.getGuests().size() > guestTable.getItems().size()) {
			// a guest was added, so the fields are ready for the next one
			guestNameField.clear();
			guestPhoneField.clear();
		}
		guestTable.getItems().setAll(data.getGuests());
		for (Guest guest : data.getGuests()) {
			if (guestBefore != null && guest.getId() == guestBefore.getId()) {
				guestTable.getSelectionModel().select(guest);
			}
		}

		if (seatingPlan.getTables().size() > tableList.getItems().size()) {
			tableNumberField.clear();
			tableSeatsField.clear();
		}
		tableList.getItems().setAll(seatingPlan.getTables());
		for (Table table : tableList.getItems()) {
			if (tableBefore != null && table.getNumber() == tableBefore.getNumber()) {
				tableList.getSelectionModel().select(table);
			}
		}

		summaryLabel.setText(summary(data.getGuests()));
		publishedLabel.setText(seatingPlan.isPublished() ? "הסידור מפורסם: כל שינוי מוצג למוזמנים מיד"
				: "הסידור עדיין לא מפורסם: המוזמנים לא רואים שולחן");
	}

	private void showPage(GuestPage page) {
		codeLabel.setText(page == null ? "ייווצר אחרי השמירה הראשונה" : page.getLink());
		if (page == null || pageEdited) {
			return;
		}
		showingPage = true;
		welcomeField.setText(page.getWelcomeText());
		showLocationBox.setSelected(page.isShowLocation());
		showTimeBox.setSelected(page.isShowTime());
		companionsBox.setSelected(page.isCompanionsAllowed());
		showingPage = false;
	}

	private String summary(List<Guest> guests) {
		int people = 0;
		int declined = 0;
		int waiting = 0;
		for (Guest guest : guests) {
			people += guest.getSeatsNeeded();
			if (guest.getRsvp() == RsvpStatus.NOT_ATTENDING) {
				declined++;
			} else if (guest.getRsvp() == RsvpStatus.PENDING) {
				waiting++;
			}
		}
		return "מגיעים (כולל מלווים): " + people + " · לא מגיעים: " + declined + " · טרם השיבו: " + waiting;
	}

	private String tableText(Guest guest) {
		Table table = seatingPlan.getTableOf(guest);
		return table == null ? "" : String.valueOf(table.getNumber());
	}

	private String describeTable(Table table) {
		int taken = table.getSeats() - seatingPlan.getFreeSeats(table);
		String text = "שולחן " + table.getNumber() + " · תפוסים " + taken + " מתוך " + table.getSeats();
		List<String> names = new ArrayList<>();
		for (Guest guest : seatingPlan.getGuestsAt(table)) {
			names.add(guest.getCompanions() == 0 ? guest.getName()
					: guest.getName() + " (ועוד " + guest.getCompanions() + ")");
		}
		return names.isEmpty() ? text : text + "\n" + String.join(", ", names);
	}

	// ---------------------------------------------------------------- helpers

	private Guest selectedGuest() {
		Guest guest = guestTable.getSelectionModel().getSelectedItem();
		if (guest == null) {
			showError("קודם צריך לבחור מוזמן מהרשימה");
		}
		return guest;
	}

	private Table selectedTable() {
		Table table = tableList.getSelectionModel().getSelectedItem();
		if (table == null) {
			showError("קודם צריך לבחור שולחן מהרשימה");
		}
		return table;
	}

	/** Reads a whole number from a text field, or shows an error and returns null. */
	private Integer readNumber(TextField field, String name) {
		try {
			return Integer.parseInt(field.getText().trim());
		} catch (NumberFormatException e) {
			showError("צריך לכתוב מספר בשדה של " + name);
			return null;
		}
	}

	/** Returns false if the server could not be reached. */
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
