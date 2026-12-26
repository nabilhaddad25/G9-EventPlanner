package com.eventplanner.server;

import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

import com.eventplanner.common.entity.ContactDetails;
import com.eventplanner.common.entity.Vendor;
import com.eventplanner.common.protocol.Message;
import com.eventplanner.common.protocol.MessageType;
import com.eventplanner.common.protocol.UpdateContactRequest;
import com.eventplanner.common.validation.ContactValidator;

import ocsf.server.AbstractServer;
import ocsf.server.ConnectionToClient;

/**
 * The OCSF server of EventPlanner. Receives Message objects from clients and
 * passes each one to the RequestHandler registered for its MessageType.
 * Starts OrderStatusScheduler when the server starts listening.
 */
public class EventPlannerServer extends AbstractServer {

    private VendorRepository repository;
    private final OrderStatusScheduler scheduler = new OrderStatusScheduler();
    private final Map<MessageType, RequestHandler> handlers = new HashMap<>(); 
    public EventPlannerServer(int port) {
        super(port);
        repository = new VendorRepository();
        handlers.put(MessageType.GET_ALL_VENDORS, (message, client) -> handleGetAllVendors(client));
        handlers.put(MessageType.UPDATE_VENDOR_CONTACT, (message, client) -> handleUpdateContact(message, client));
        new OrderHandlers().registerAll(handlers);
        new VendorApprovalHandlers().registerAll(handlers);
        new GuestHandlers().registerAll(handlers);
    }

    @Override
    protected void handleMessageFromClient(Object msg, ConnectionToClient client) {
        if (msg instanceof Message message) {
            System.out.println("<- " + client + " " + message.getType());
            RequestHandler handler = handlers.get(message.getType());
            if (handler == null) {
                send(client, Message.error("סוג הודעה לא נתמך בשרת: " + message.getType()));
            } else {
                handler.handle(message, client);
            }
        } else {
            System.out.println("Unknown object from " + client + ": " + msg);
            send(client, Message.error("השרת קיבל הודעה בפורמט לא מוכר"));
        }
    }

    private void handleGetAllVendors(ConnectionToClient client) {
        try {
            send(client, Message.vendorList(repository.findAll()));
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            send(client, Message.error("שגיאה בגישה למסד הנתונים"));
        }
    }

    private void handleUpdateContact(Message message, ConnectionToClient client) {
        UpdateContactRequest request = message.getUpdateRequest();
        if (request == null) {
            send(client, Message.error("בקשת העדכון חסרה או פגומה"));
            return;
        }
        int vendorId = request.getVendorId();
        ContactDetails contact = ContactValidator.normalize(request.getContact());
        Map<?, String> errors = ContactValidator.validate(contact);
        if (!errors.isEmpty()) {
            String reason = String.join("\n", errors.values());
            send(client, Message.updateFailed(vendorId, "פרטי הקשר אינם תקינים:\n" + reason));
            return;
        }

        try {
            Vendor updated = repository.updateContact(vendorId, contact);
            if (updated == null) {
                send(client, Message.updateFailed(vendorId, "ספק מספר " + vendorId + " לא נמצא במאגר"));
                return;
            }
            System.out.println("   updated vendor " + vendorId + " -> " + updated.getContact());
            send(client, Message.updateSuccess(updated,
                    "פרטי הקשר של \"" + updated.getName() + "\" עודכנו בהצלחה"));
            sendToAllClients(Message.vendorList(repository.findAll()));
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            send(client, Message.updateFailed(vendorId, "שגיאה בשמירת העדכון במסד הנתונים"));
        }
    }
    
    private void send(ConnectionToClient client, Message message) {
        try {
            client.sendToClient(message);
            System.out.println("-> " + client + " " + message.getType());
        } catch (IOException e) {
            System.out.println("Could not send " + message.getType() + " to " + client + ": " + e.getMessage());
        }
    }

    @Override
    protected void serverStarted() {
        System.out.println("Server listening on port " + getPort());
        scheduler.start();
    }

    @Override
    protected void serverStopped() {
        System.out.println("Server stopped listening");
        scheduler.stop();
    }

    @Override
    protected void clientConnected(ConnectionToClient client) {
        System.out.println("Client connected: " + client);
    }

    @Override
    protected void clientDisconnected(ConnectionToClient client) {
        System.out.println("Client disconnected");
    }
}