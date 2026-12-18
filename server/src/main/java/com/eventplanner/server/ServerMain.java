package com.eventplanner.server;

public class ServerMain {

    public static void main(String[] args) throws Exception {
        EventPlannerServer server = new EventPlannerServer(3000);
        server.listen();
    }
}