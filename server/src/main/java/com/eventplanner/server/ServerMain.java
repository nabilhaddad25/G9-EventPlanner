package com.eventplanner.server;

/**
 * Entry point of the server: starts EventPlannerServer on port 3000.
 */
public class ServerMain {

    public static void main(String[] args) throws Exception {
        EventPlannerServer server = new EventPlannerServer(3000);
        server.listen();
    }
}