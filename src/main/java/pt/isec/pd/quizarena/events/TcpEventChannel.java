package pt.isec.pd.quizarena.events;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// TCP: a thread accepts observers on a ServerSocket; each event is sent as one JSON line
@Component
public class TcpEventChannel implements EventChannel {

    private static final Logger log = LoggerFactory.getLogger(TcpEventChannel.class);

    @Value("${events.tcp.port}")
    private int port;

    private final JsonMapper jsonMapper;
    private final List<PrintWriter> clients = new CopyOnWriteArrayList<>(); // thread-safe list
    private ServerSocket serverSocket;

    @Autowired
    public TcpEventChannel(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @PostConstruct
    public void start() {
        Thread acceptThread = new Thread(this::acceptClients, "tcp-events");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    private void acceptClients() {
        try {
            serverSocket = new ServerSocket(port);
            log.info("TCP events on port {}", port);
            while (true) {
                Socket socket = serverSocket.accept();
                PrintWriter out = new PrintWriter(
                        new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
                clients.add(out);
                log.info("TCP observer connected: {} (total {})", socket.getRemoteSocketAddress(), clients.size());
            }
        } catch (IOException e) {
            log.info("TCP events stopped: {}", e.getMessage());
        }
    }

    @Override
    public void publish(DomainEvent event) {
        String line = jsonMapper.writeValueAsString(event);
        for (PrintWriter out : clients) {
            out.println(line);
            // PrintWriter does not throw exceptions: checkError() is true if the client is gone
            if (out.checkError()) {
                clients.remove(out);
                out.close();
                log.info("TCP observer removed (total {})", clients.size());
            }
        }
    }

    @PreDestroy
    public void stop() throws IOException {
        if (serverSocket != null) {
            serverSocket.close();
        }
    }
}
