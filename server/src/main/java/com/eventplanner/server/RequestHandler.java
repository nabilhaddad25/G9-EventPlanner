package com.eventplanner.server;
import com.eventplanner.common.protocol.Message;
import ocsf.server.ConnectionToClient;

/**
 * Handles one type of client request (Command pattern).
 * EventPlannerServer keeps a map from MessageType to its handler.
 */
public interface RequestHandler {
  void handle(Message message, ConnectionToClient client);
  
}
