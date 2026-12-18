package com.eventplanner.client.boundary;

import com.eventplanner.client.control.EventPlannerClient;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.NodeOrientation;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.HBox;

/**
 * Boundary: connection screen. The user enters the server's address and port
 * (the system runs over TCP/IP in a LAN, Req 11.6) and connects.
 */
public class ConnectController {

    @FXML private TextField hostField;
    @FXML private TextField portField;
    @FXML private Button connectButton;
    @FXML private HBox progressBox;
    @FXML private ProgressIndicator connectProgress;
    @FXML private Label errorLabel;

    private final EventPlannerClient client = EventPlannerClient.getInstance();

    @FXML
    private void initialize() {
        hostField.setText(client.getHost());
        portField.setText(String.valueOf(client.getPort()));
        hostField.setNodeOrientation(NodeOrientation.LEFT_TO_RIGHT);
        portField.setNodeOrientation(NodeOrientation.LEFT_TO_RIGHT);
        // The port field accepts digits only (max 5).
        portField.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("\\d{0,5}") ? change : null));
        hostField.setOnAction(event -> onConnect());
        portField.setOnAction(event -> onConnect());
        setBusy(false);
        hideError();
        Platform.runLater(connectButton::requestFocus);
    }

    @FXML
    private void onConnect() {
        if (connectButton.isDisabled()) {
            return;
        }
        String host = hostField.getText().strip();
        if (host.isEmpty()) {
            showError("יש להזין כתובת שרת (לדוגמה: localhost או 192.168.1.20)");
            hostField.requestFocus();
            return;
        }
        int port;
        try {
            port = Integer.parseInt(portField.getText().strip());
        } catch (NumberFormatException e) {
            port = -1;
        }
        if (port < 1 || port > 65535) {
            showError("יש להזין מספר פורט בין 1 ל-65535");
            portField.requestFocus();
            return;
        }

        hideError();
        setBusy(true);
        final int targetPort = port;
        Task<Void> connectTask = new Task<>() {
            @Override
            protected Void call() throws Exception {
                client.connect(host, targetPort);
                return null;
            }
        };
        connectTask.setOnSucceeded(event -> SceneNavigator.showVendorManagementScreen());
        connectTask.setOnFailed(event -> {
            setBusy(false);
            showError("לא ניתן להתחבר לשרת " + host + ":" + targetPort + ".\n"
                    + "ודאו שהשרת פועל ושהכתובת והפורט נכונים.");
        });
        Thread thread = new Thread(connectTask, "connect-to-server");
        thread.setDaemon(true);
        thread.start();
    }

    private void setBusy(boolean busy) {
        connectButton.setDisable(busy);
        hostField.setDisable(busy);
        portField.setDisable(busy);
        progressBox.setVisible(busy);
        progressBox.setManaged(busy);
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
