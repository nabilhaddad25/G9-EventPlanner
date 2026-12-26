package com.eventplanner.client.boundary;

import java.io.IOException;
import java.io.Serializable;

import com.eventplanner.client.control.EventPlannerClient;
import com.eventplanner.client.control.ServerResponseListener;
import com.eventplanner.common.entity.ContactDetails;
import com.eventplanner.common.entity.Vendor;
import com.eventplanner.common.entity.VendorStatus;
import com.eventplanner.common.protocol.Message;
import com.eventplanner.common.protocol.MessageType;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;

/**
 * Boundary: the system manager's screen for approving new vendors (PB-05, SUC-18).
 * Shows the vendors that wait for approval and the details of the selected one,
 * and sends the manager's decision to the server.
 */
public class AdminVendorsUI implements ServerResponseListener {

	// true from the moment a decision was sent until the server answers it
	private boolean waitingForAnswer = false;

	@FXML
	private ListView<Vendor> pendingList;

	@FXML
	private Label countLabel;

	@FXML
	private Label nameLabel;

	@FXML
	private Label servicesLabel;

	@FXML
	private Label cityLabel;

	@FXML
	private Label contactNameLabel;

	@FXML
	private Label phoneLabel;

	@FXML
	private Label emailLabel;

	@FXML
	private Label addressLabel;

	@FXML
	private Button approveButton;

	@FXML
	private Button rejectButton;

	@FXML
	private Label statusLabel;

	// ---------------------------------------------------------------- start of the screen

	/** Called by JavaFX after all the @FXML fields were filled. */
	@FXML
	private void initialize() {
		pendingList.setPlaceholder(new Label("אין ספקים שממתינים לאישור"));
		pendingList.setCellFactory(list -> new ListCell<Vendor>() {
			@Override
			protected void updateItem(Vendor vendor, boolean empty) {
				super.updateItem(vendor, empty);
				setText(empty || vendor == null ? null
						: vendor.getName() + "\n" + vendor.getServiceTypesDisplay() + " · " + vendor.getCity());
			}
		});
		pendingList.getSelectionModel().selectedItemProperty()
				.addListener((observable, oldVendor, newVendor) -> showVendor(newVendor));
		showVendor(null);

		EventPlannerClient.getInstance().addListener(this);
		requestPendingVendors();
	}

	// ---------------------------------------------------------------- answers from the server

	@Override
	public void onServerMessage(Message message) {
		switch (message.getType()) {
		case VENDOR_LIST:
			showPendingVendors(message);
			break;
		case SUCCESS:
			if (waitingForAnswer) {
				waitingForAnswer = false;
				showSuccess(message.getText());
				requestPendingVendors();
			}
			break;
		case ERROR:
			showError(message.getText());
			if (waitingForAnswer) {
				// the decision was refused, so the list on the screen may be out of date
				waitingForAnswer = false;
				requestPendingVendors();
			}
			break;
		default:
			// messages of other screens are not for this screen
			break;
		}
		updateButtons();
	}

	@Override
	public void onConnectionLost(String reason) {
		waitingForAnswer = false;
		updateButtons();
		showError(reason);
	}

	// ---------------------------------------------------------------- user actions

	@FXML
	private void onApprove() {
		Vendor vendor = pendingList.getSelectionModel().getSelectedItem();
		if (vendor == null) {
			return;
		}
		boolean confirmed = Dialogs.confirm("אישור ספק", "לאשר את \"" + vendor.getName()
				+ "\"? הפרופיל יפורסם בקטלוג והספק יוכל לקבל הזמנות.", "אישור הספק", "חזרה");
		if (confirmed) {
			sendDecision(MessageType.APPROVE_VENDOR, vendor);
		}
	}

	@FXML
	private void onReject() {
		Vendor vendor = pendingList.getSelectionModel().getSelectedItem();
		if (vendor == null) {
			return;
		}
		boolean confirmed = Dialogs.confirm("דחיית ספק",
				"לדחות את \"" + vendor.getName() + "\"? הספק לא יופיע בקטלוג.", "דחיית הספק", "חזרה");
		if (confirmed) {
			sendDecision(MessageType.REJECT_VENDOR, vendor);
		}
	}

	@FXML
	private void onRefresh() {
		showInfo("");
		requestPendingVendors();
	}

	@FXML
	private void onBack() {
		// stop listening before the screen is replaced, so answers do not reach a closed screen
		EventPlannerClient.getInstance().removeListener(this);
		SceneNavigator.showVendorManagementScreen();
	}

	// ---------------------------------------------------------------- showing what the server sent

	private void showPendingVendors(Message message) {
		Vendor selected = pendingList.getSelectionModel().getSelectedItem();
		pendingList.getItems().clear();
		for (Vendor vendor : message.getVendorList()) {
			// the server also sends the list of ALL vendors to every client after a contact update,
			// so keep only the vendors that wait for approval
			if (vendor.getStatus() == VendorStatus.PENDING_APPROVAL) {
				pendingList.getItems().add(vendor);
				if (selected != null && selected.getId() == vendor.getId()) {
					pendingList.getSelectionModel().select(vendor);
				}
			}
		}
		countLabel.setText("ממתינים לאישור: " + pendingList.getItems().size());
	}

	private void showVendor(Vendor vendor) {
		if (vendor == null) {
			nameLabel.setText("בחרו ספק מהרשימה");
			servicesLabel.setText("");
			cityLabel.setText("");
			contactNameLabel.setText("");
			phoneLabel.setText("");
			emailLabel.setText("");
			addressLabel.setText("");
		} else {
			ContactDetails contact = vendor.getContact();
			nameLabel.setText(vendor.getName());
			servicesLabel.setText(vendor.getServiceTypesDisplay());
			cityLabel.setText(vendor.getCity());
			contactNameLabel.setText(contact.getContactName());
			phoneLabel.setText(contact.getPhone());
			emailLabel.setText(contact.getEmail());
			addressLabel.setText(contact.getAddress().isEmpty() ? "לא הוזנה" : contact.getAddress());
		}
		updateButtons();
	}

	/** A decision is possible only when a vendor is selected and no other decision is being sent. */
	private void updateButtons() {
		boolean disabled = waitingForAnswer || pendingList.getSelectionModel().getSelectedItem() == null;
		approveButton.setDisable(disabled);
		rejectButton.setDisable(disabled);
	}

	// ---------------------------------------------------------------- helpers

	private void requestPendingVendors() {
		send(MessageType.GET_PENDING_VENDORS, null);
	}

	private void sendDecision(MessageType type, Vendor vendor) {
		if (send(type, vendor.getId())) {
			waitingForAnswer = true;
			showInfo("הבקשה נשלחה לשרת...");
			updateButtons();
		}
	}

	/** Returns false if the server could not be reached. */
	private boolean send(MessageType type, Serializable payload) {
		try {
			EventPlannerClient.getInstance().sendRequest(new Message(type, payload, null));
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
