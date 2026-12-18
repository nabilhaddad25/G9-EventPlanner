package com.eventplanner.client;

import com.eventplanner.client.boundary.SceneNavigator;
import com.eventplanner.client.control.EventPlannerClient;
import javafx.application.Application;
import javafx.stage.Stage;

/** The JavaFX application: opens the connection screen and closes the connection on exit. */
public class EventPlannerApp extends Application {

    public static final String WINDOW_TITLE = "EventPlanner – אב-טיפוס ניהול ספקים";

    @Override
    public void start(Stage stage) {
        SceneNavigator.init(stage);
        stage.setTitle(WINDOW_TITLE);
        stage.setMinWidth(980);
        stage.setMinHeight(620);
        stage.setOnCloseRequest(event -> {
            if (!SceneNavigator.confirmExit()) {
                event.consume();
            }
        });
        SceneNavigator.showConnectScreen();
        stage.show();
    }

    @Override
    public void stop() {
        SceneNavigator.disposeCurrentScreen();
        EventPlannerClient.getInstance().disconnect();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
