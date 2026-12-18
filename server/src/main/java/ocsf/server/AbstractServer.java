package ocsf.server;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

/**
 * OCSF server side (Object Client-Server Framework, Lloyd &amp; Laganière).
 *
 * <p>Minimal implementation with the same API as the course's OCSF {@code AbstractServer}
 * (listen, stopListening, close, sendToAllClients, getClientConnections and the hooks).
 * Used only by the mock server. The real server can use the course's original OCSF.</p>
 */
public abstract class AbstractServer implements Runnable {

    private ServerSocket serverSocket;
    private volatile Thread connectionListener;
    private volatile boolean readyToStop = true;
    private final ThreadGroup clientThreadGroup;

    private int port;
    private int timeout = 500;
    private int backlog = 10;

    public AbstractServer(int port) {
        this.port = port;
        this.clientThreadGroup = new ThreadGroup("ConnectionToClient threads") {
            @Override
            public void uncaughtException(Thread thread, Throwable throwable) {
                if (thread instanceof ConnectionToClient client) {
                    clientException(client, throwable);
                }
            }
        };
    }

    // ------------------------------------------------------------------ control

    /** Starts listening for client connections on the configured port. */
    public final void listen() throws IOException {
        if (isListening()) {
            return;
        }
        if (serverSocket == null) {
            serverSocket = new ServerSocket(port, backlog);
        }
        serverSocket.setSoTimeout(timeout);
        readyToStop = false;
        Thread listener = new Thread(this, "OCSF-server-listener");
        connectionListener = listener;
        listener.start();
    }

    /** Stops accepting new clients; connected clients stay connected. */
    public final void stopListening() {
        readyToStop = true;
    }

    /** Stops listening and disconnects every client. */
    public final synchronized void close() throws IOException {
        if (serverSocket == null) {
            return;
        }
        stopListening();
        try {
            serverSocket.close();
        } finally {
            for (ConnectionToClient client : getConnectedClients()) {
                try {
                    client.close();
                } catch (Exception ignored) {
                    // best effort
                }
            }
            serverSocket = null;
            serverClosed();
        }
    }

    /** Sends the object to every connected client; failures for a single client are ignored. */
    public void sendToAllClients(Object msg) {
        for (ConnectionToClient client : getConnectedClients()) {
            try {
                client.sendToClient(msg);
            } catch (Exception ignored) {
                // that client is disconnecting
            }
        }
    }

    public final boolean isListening() {
        return connectionListener != null;
    }

    /** Same as OCSF: the client connections as Thread objects. */
    public final synchronized Thread[] getClientConnections() {
        return getConnectedClients().toArray(new Thread[0]);
    }

    public final int getNumberOfClients() {
        return getConnectedClients().size();
    }

    public final int getPort() {
        return port;
    }

    public final void setPort(int port) {
        this.port = port;
    }

    public final void setTimeout(int timeout) {
        this.timeout = timeout;
    }

    public final void setBacklog(int backlog) {
        this.backlog = backlog;
    }

    // ------------------------------------------------------------------ listener thread

    @Override
    public final void run() {
        serverStarted();
        try {
            while (!readyToStop) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    synchronized (this) {
                        new ConnectionToClient(clientThreadGroup, clientSocket, this);
                    }
                } catch (InterruptedIOException timeoutExpired) {
                    // accept() timed out - loop again to check readyToStop
                }
            }
        } catch (IOException exception) {
            if (!readyToStop) {
                readyToStop = true;
                listeningException(exception);
            }
        } finally {
            readyToStop = true;
            connectionListener = null;
            serverStopped();
        }
    }

    // ------------------------------------------------------------------ hooks

    protected void clientConnected(ConnectionToClient client) {
    }

    protected void clientDisconnected(ConnectionToClient client) {
    }

    protected void clientException(ConnectionToClient client, Throwable exception) {
    }

    protected void listeningException(Throwable exception) {
    }

    protected void serverStarted() {
    }

    protected void serverStopped() {
    }

    protected void serverClosed() {
    }

    /** Called (one message at a time) for every object received from a client. */
    protected abstract void handleMessageFromClient(Object msg, ConnectionToClient client);

    // ------------------------------------------------------------------ internals

    final synchronized void receiveMessageFromClient(Object msg, ConnectionToClient client) {
        handleMessageFromClient(msg, client);
    }

    private List<ConnectionToClient> getConnectedClients() {
        Thread[] threads = new Thread[clientThreadGroup.activeCount() + 8];
        int count = clientThreadGroup.enumerate(threads);
        List<ConnectionToClient> clients = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            if (threads[i] instanceof ConnectionToClient client) {
                clients.add(client);
            }
        }
        return clients;
    }
}
