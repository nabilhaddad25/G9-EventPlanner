package com.eventplanner.client.control;

import com.eventplanner.common.protocol.Message;

/**
 * Observer of server events (Observer design pattern). Screens implement this interface and
 * register with {@link EventPlannerClient#addListener}. Both methods are always called on the
 * JavaFX Application Thread, so implementations may update the GUI directly.
 */
public interface ServerResponseListener {

    /** A message arrived from the server. */
    void onServerMessage(Message message);

    /** The connection to the server was lost unexpectedly. */
    void onConnectionLost(String reason);
}
