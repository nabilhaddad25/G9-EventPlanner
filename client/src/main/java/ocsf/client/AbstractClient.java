package ocsf.client;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.net.SocketException;

/**
 * OCSF client side (Object Client-Server Framework, Lloyd &amp; Laganière).
 *
 * <p>Minimal implementation with the same public/protected API as the course's OCSF
 * {@code AbstractClient}: openConnection, sendToServer, closeConnection, isConnected,
 * get/setHost, get/setPort, getInetAddress and the hook methods. If your course provided
 * the original OCSF sources, you can delete this package and use theirs instead - the
 * EventPlanner client only depends on this API.</p>
 *
 * <p>Messages arrive on a background reader thread, NOT on the JavaFX thread.</p>
 */
public abstract class AbstractClient implements Runnable {

    private final Object sendLock = new Object();

    private Socket clientSocket;
    private ObjectOutputStream output;
    private ObjectInputStream input;
    private volatile Thread clientReader;
    private volatile boolean readyToStop = true;

    private String host;
    private int port;

    public AbstractClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    // ------------------------------------------------------------------ connection control

    /** Opens the connection to the server and starts the reader thread. */
    public final void openConnection() throws IOException {
        if (isConnected()) {
            return;
        }
        try {
            clientSocket = new Socket(host, port);
            // Output stream first (and flushed) so the server's ObjectInputStream can read the header.
            output = new ObjectOutputStream(clientSocket.getOutputStream());
            output.flush();
            input = new ObjectInputStream(clientSocket.getInputStream());
        } catch (IOException ex) {
            try {
                closeAll();
            } catch (Exception ignored) {
                // already failing - report the original exception
            }
            throw ex;
        }
        readyToStop = false;
        Thread reader = new Thread(this, "OCSF-client-reader");
        reader.setDaemon(true);
        clientReader = reader;
        reader.start();
    }

    /**
     * Sends an object to the server. The stream is reset after each message, so an object that
     * is modified and sent again is transmitted with its new state.
     */
    public void sendToServer(Object msg) throws IOException {
        synchronized (sendLock) {
            if (clientSocket == null || output == null) {
                throw new SocketException("socket does not exist");
            }
            output.writeObject(msg);
            output.flush();
            output.reset();
        }
    }

    /** Closes the connection. {@link #connectionClosed()} is called afterwards. */
    public final void closeConnection() throws IOException {
        readyToStop = true;
        try {
            closeAll();
        } finally {
            connectionClosed();
        }
    }

    public final boolean isConnected() {
        Thread reader = clientReader;
        return reader != null && reader.isAlive();
    }

    // ------------------------------------------------------------------ accessors

    public final String getHost() {
        return host;
    }

    public final void setHost(String host) {
        this.host = host;
    }

    public final int getPort() {
        return port;
    }

    public final void setPort(int port) {
        this.port = port;
    }

    public final InetAddress getInetAddress() {
        Socket socket = clientSocket;
        return socket == null ? null : socket.getInetAddress();
    }

    // ------------------------------------------------------------------ reader thread

    @Override
    public final void run() {
        connectionEstablished();
        try {
            while (!readyToStop) {
                Object msg = input.readObject();
                if (!readyToStop) {
                    handleMessageFromServer(msg);
                }
            }
        } catch (Exception exception) {
            if (!readyToStop) {
                try {
                    closeAll();
                } catch (Exception ignored) {
                    // the connection is gone anyway
                }
                readyToStop = true;
                connectionException(exception);
            }
        } finally {
            clientReader = null;
        }
    }

    // ------------------------------------------------------------------ hooks

    /** Called after the connection has been closed with {@link #closeConnection()}. */
    protected void connectionClosed() {
    }

    /** Called when the connection is lost unexpectedly (e.g. the server stopped). */
    protected void connectionException(Exception exception) {
    }

    /** Called on the reader thread right after the connection is established. */
    protected void connectionEstablished() {
    }

    /** Called on the reader thread for every object received from the server. */
    protected abstract void handleMessageFromServer(Object msg);

    // ------------------------------------------------------------------ internals

    private void closeAll() throws IOException {
        try {
            if (clientSocket != null) {
                clientSocket.close();
            }
            if (output != null) {
                output.close();
            }
            if (input != null) {
                input.close();
            }
        } finally {
            output = null;
            input = null;
            clientSocket = null;
        }
    }
}
