package ocsf.server;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.net.SocketException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * OCSF: one thread per connected client. Same API as the course's OCSF
 * {@code ConnectionToClient} (sendToClient, close, getInetAddress, setInfo/getInfo).
 */
public class ConnectionToClient extends Thread {

    private final AbstractServer server;
    private final Object sendLock = new Object();
    private final Map<String, Object> savedInfo = new ConcurrentHashMap<>();

    private Socket clientSocket;
    private ObjectInputStream input;
    private ObjectOutputStream output;
    private volatile boolean readyToStop;

    ConnectionToClient(ThreadGroup group, Socket clientSocket, AbstractServer server) throws IOException {
        super(group, "OCSF-client-" + clientSocket.getRemoteSocketAddress());
        this.clientSocket = clientSocket;
        this.server = server;
        clientSocket.setSoTimeout(0);
        try {
            output = new ObjectOutputStream(clientSocket.getOutputStream());
            output.flush();
            input = new ObjectInputStream(clientSocket.getInputStream());
        } catch (IOException ex) {
            try {
                closeAll();
            } catch (Exception ignored) {
                // report the original exception
            }
            throw ex;
        }
        readyToStop = false;
        setDaemon(true);
        start();
    }

    /** Sends an object to this client. The stream is reset so re-sent objects carry their new state. */
    public void sendToClient(Object msg) throws IOException {
        synchronized (sendLock) {
            if (clientSocket == null || output == null) {
                throw new SocketException("socket does not exist");
            }
            output.writeObject(msg);
            output.flush();
            output.reset();
        }
    }

    public final void close() throws IOException {
        readyToStop = true;
        closeAll();
    }

    public final InetAddress getInetAddress() {
        Socket socket = clientSocket;
        return socket == null ? null : socket.getInetAddress();
    }

    public void setInfo(String infoType, Object info) {
        savedInfo.put(infoType, info);
    }

    public Object getInfo(String infoType) {
        return savedInfo.get(infoType);
    }

    @Override
    public final void run() {
        server.clientConnected(this);
        try {
            while (!readyToStop) {
                Object msg = input.readObject();
                server.receiveMessageFromClient(msg, this);
            }
        } catch (Exception exception) {
            if (!readyToStop) {
                try {
                    closeAll();
                } catch (Exception ignored) {
                    // already disconnected
                }
                server.clientException(this, exception);
            }
        } finally {
            readyToStop = true;
            server.clientDisconnected(this);
        }
    }

    @Override
    public String toString() {
        InetAddress address = getInetAddress();
        return address == null ? "(disconnected client)" : address.getHostName() + " (" + address.getHostAddress() + ")";
    }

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
