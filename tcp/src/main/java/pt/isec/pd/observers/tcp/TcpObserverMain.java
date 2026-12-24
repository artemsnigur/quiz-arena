package pt.isec.pd.observers.tcp;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

// Connects to the TCP port of the API and prints every event line (JSON) it receives
public class TcpObserverMain {
    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 9091;

        System.out.printf("[TCP Observer] Connecting to %s:%d...%n", host, port);
        try (Socket socket = new Socket(host, port);
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

            System.out.println("[TCP Observer] Connected. Waiting for events...");
            String line;
            while ((line = in.readLine()) != null) { // blocks until the next event
                System.out.println("[TCP EVENT] " + line);
            }
            System.out.println("[TCP Observer] Server closed the connection.");
        } catch (Exception e) {
            System.err.println("[TCP Observer] Disconnected: " + e.getMessage());
        }
    }
}
