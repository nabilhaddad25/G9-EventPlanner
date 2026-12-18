package com.eventplanner.client;

/**
 * Entry point - RUN THIS CLASS from IntelliJ.
 *
 * <p>It deliberately does not extend {@code Application}: when the main class extends
 * Application and JavaFX is on the class path (a normal Maven project without
 * module-info.java), Java refuses to start with "JavaFX runtime components are missing".
 * Starting through this separate class avoids that error.</p>
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        EventPlannerApp.main(args);
    }
}
