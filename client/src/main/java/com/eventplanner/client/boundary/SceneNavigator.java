package com.eventplanner.client.boundary;

import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.Objects;

/**
 * Switches between the application's screens (FXML views) inside the single
 * main window.
 */
public final class SceneNavigator {

	private static final String VIEW_FOLDER = "/com/eventplanner/client/view/";
	static final String STYLESHEET = Objects
			.requireNonNull(SceneNavigator.class.getResource(VIEW_FOLDER + "styles.css"),
					"styles.css not found - check src/main/resources")
			.toExternalForm();

	private static final double PREFERRED_WIDTH = 1320;
	private static final double PREFERRED_HEIGHT = 800;

	private static Stage stage;
	private static Object currentController;

	private SceneNavigator() {
	}

	public static void init(Stage primaryStage) {
		stage = primaryStage;
	}

	public static void showConnectScreen() {
		show("connect.fxml");
	}

	public static void showVendorManagementScreen() {
		show("vendor_management.fxml");
	}

	public static void showNegotiationScreen() {
		show("negotiation_order.fxml");
	}

	public static void showAdminVendorsScreen() {
		show("admin_vendors.fxml");
	}

	public static void showGuestManagementScreen() {
		show("guest_management.fxml");
	}

	public static void showGuestPortalScreen() {
		show("guest_portal.fxml");
	}

	/**
	 * Asks the current screen whether the window may close (e.g. unsaved changes).
	 */
	public static boolean confirmExit() {
		if (currentController instanceof VendorManagementController screen) {
			return screen.confirmExit();
		}
		return true;
	}

	public static void disposeCurrentScreen() {
		if (currentController instanceof VendorManagementController screen) {
			screen.dispose();
		}
		currentController = null;
	}

	static Window getWindow() {
		return stage;
	}

	private static void show(String fxmlFile) {
		URL location = SceneNavigator.class.getResource(VIEW_FOLDER + fxmlFile);
		if (location == null) {
			throw new IllegalStateException("View not found: " + VIEW_FOLDER + fxmlFile);
		}
		disposeCurrentScreen();
		FXMLLoader loader = new FXMLLoader(location);
		Parent root;
		try {
			root = loader.load();
		} catch (IOException e) {
			throw new UncheckedIOException("Could not load view " + fxmlFile, e);
		}
		currentController = loader.getController();

		Scene scene = stage.getScene();
		if (scene == null) {
			Rectangle2D screen = Screen.getPrimary().getVisualBounds();
			double width = Math.min(PREFERRED_WIDTH, screen.getWidth() * 0.95);
			double height = Math.min(PREFERRED_HEIGHT, screen.getHeight() * 0.92);
			scene = new Scene(root, width, height);
			scene.getStylesheets().add(STYLESHEET);
			stage.setScene(scene);
		} else {
			scene.setRoot(root);
		}
	}
}
