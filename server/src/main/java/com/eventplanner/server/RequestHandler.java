package com.eventplanner.server;
import com.eventplanner.common.protocol.Message;
import ocsf.server.ConnectionToClient;

public interface RequestHandler {
  void handle(Message message, ConnectionToClient client);
  
}
