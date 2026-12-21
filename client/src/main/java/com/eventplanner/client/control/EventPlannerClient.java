package com.eventplanner.client.control;

import com.eventplanner.common.entity.ContactDetails;
import com.eventplanner.common.protocol.Message;
import javafx.application.Platform;
import ocsf.client.AbstractClient;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Control-layer class that connects the GUI to the server through OCSF.
 *
 * <ul>
 *   <li><b>Singleton</b> - the whole application shares one connection: {@link #getInstance()}.</li>
 *   <li><b>Observer</b> - screens subscribe with {@link #addListener}; every server message is
 *       forwarded to them on the JavaFX thread (OCSF delivers messages on a background thread,
 *       and JavaFX controls may only be changed on the JavaFX thread).</li>
 * </ul>
 */
public final class EventPlannerClient extends AbstractClient {

    public static final String DEFAULT_HOST = "localhost";
    public static final int DEFAULT_PORT = 3000;

    private static EventPlannerClient instance;

    private final List<ServerResponseListener> listeners = new CopyOnWriteArrayList<>();
    private volatile boolean closingByUser;
    private volatile boolean connectionLossReported;

    private EventPlannerClient(String host, int port) {
        super(host, port);
    }

    public static synchronized EventPlannerClient getInstance() {
        if (instance == null) {
            instance = new EventPlannerClient(DEFAULT_HOST, DEFAULT_PORT);
        }
        return instance;
    }

    // ------------------------------------------------------------------ connection

    /** Connects to the given server. Blocking - call it from a background thread. */
    public synchronized void connect(String host, int port) throws IOException {
        if (isConnected()) {
            disconnect();
        }
        setHost(host);
        setPort(port);
        closingByUser = false;
        connectionLossReported = false;
        openConnection();
    }

    /** Closes the connection on purpose (no "connection lost" event is raised). */
    public synchronized void disconnect() {
        closingByUser = true;
        if (!isConnected()) {
            return;
        }
        try {
            closeConnection();
        } catch (IOException ignored) {
            // closing anyway
        }
    }

    // ------------------------------------------------------------------ requests

    /** Asks the server for all vendors. The answer arrives as a VENDOR_LIST message. */
    public void requestAllVendors() throws IOException {
        sendToServer(Message.getAllVendors());
    }

    /** Asks the server to update a vendor's contact details. The answer is UPDATE_SUCCESS or UPDATE_FAILED. */
    public void requestContactUpdate(int vendorId, ContactDetails contact) throws IOException {
        sendToServer(Message.updateContact(vendorId, contact));
    }
    
    public void sendRequest(Message message) throws IOException{
    	sendToServer(message);
    }

    // ------------------------------------------------------------------ observers

    public void addListener(ServerResponseListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(ServerResponseListener listener) {
        listeners.remove(listener);
    }

    // ------------------------------------------------------------------ OCSF hooks (background thread)

    @Override
    protected void handleMessageFromServer(Object msg) {
        Message message;
        if (msg instanceof Message received) {
            message = received;
        } else {
            message = Message.error("התקבלה מהשרת הודעה בפורמט לא מוכר: "
                    + (msg == null ? "null" : msg.getClass().getSimpleName()));
        }
        notifyListeners(listener -> listener.onServerMessage(message));
    }

    @Override
    protected void connectionException(Exception exception) {
        reportConnectionLost("החיבור לשרת נותק באופן לא צפוי.");
    }

    @Override
    protected void connectionClosed() {
        if (!closingByUser) {
            reportConnectionLost("השרת סגר את החיבור.");
        }
    }

    private void reportConnectionLost(String reason) {
        if (connectionLossReported) {
            return;
        }
        connectionLossReported = true;
        notifyListeners(listener -> listener.onConnectionLost(reason));
    }

    private void notifyListeners(Consumer<ServerResponseListener> event) {
        Platform.runLater(() -> {
            for (ServerResponseListener listener : listeners) {
                try {
                    event.accept(listener);
                } catch (RuntimeException e) {
                    // one faulty screen must not stop the others from receiving the event
                    e.printStackTrace();
                }
            }
        });
    }
}
