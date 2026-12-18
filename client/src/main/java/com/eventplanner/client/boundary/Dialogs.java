package com.eventplanner.client.boundary;

import javafx.geometry.NodeOrientation;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.layout.Region;
import javafx.stage.Window;

import java.util.Optional;

/** Right-to-left (Hebrew) message dialogs with the application's style. */
final class Dialogs {

    private Dialogs() {
    }

    static void error(String title, String message) {
        create(Alert.AlertType.ERROR, title, message, ButtonType.OK).showAndWait();
    }

    static void info(String title, String message) {
        create(Alert.AlertType.INFORMATION, title, message, ButtonType.OK).showAndWait();
    }

    /** @return {@code true} if the user chose the confirm button */
    static boolean confirm(String title, String message, String confirmText, String cancelText) {
        ButtonType confirm = new ButtonType(confirmText, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType(cancelText, ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = create(Alert.AlertType.CONFIRMATION, title, message, confirm, cancel);
        Optional<ButtonType> choice = alert.showAndWait();
        return choice.isPresent() && choice.get() == confirm;
    }

    private static Alert create(Alert.AlertType type, String title, String message, ButtonType... buttons) {
        Alert alert = new Alert(type, message, buttons);
        Window owner = SceneNavigator.getWindow();
        if (owner != null && owner.isShowing()) {
            alert.initOwner(owner);
        }
        alert.setTitle(title);
        alert.setHeaderText(title);
        DialogPane pane = alert.getDialogPane();
        pane.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        pane.getStylesheets().add(SceneNavigator.STYLESHEET);
        pane.setMinHeight(Region.USE_PREF_SIZE);
        pane.setPrefWidth(460);
        return alert;
    }
}
