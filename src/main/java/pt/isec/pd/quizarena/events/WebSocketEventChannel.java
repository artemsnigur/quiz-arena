package pt.isec.pd.quizarena.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

// WebSocket on /ws/events: each event goes to every open session
// as a JSON-RPC 2.0 notification (method "onEvent", no "id" because no answer is expected)
@Component
public class WebSocketEventChannel extends TextWebSocketHandler implements EventChannel {

    private static final Logger log = LoggerFactory.getLogger(WebSocketEventChannel.class);

    private final JsonMapper jsonMapper;
    private final List<WebSocketSession> sessions = new CopyOnWriteArrayList<>();

    @Autowired
    public WebSocketEventChannel(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.add(session);
        log.info("WebSocket observer connected (total {})", sessions.size());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session);
        log.info("WebSocket observer disconnected (total {})", sessions.size());
    }

    @Override
    public void publish(DomainEvent event) {
        Map<String, Object> notification = new LinkedHashMap<>();
        notification.put("jsonrpc", "2.0");
        notification.put("method", "onEvent");
        notification.put("params", event);
        TextMessage message = new TextMessage(jsonMapper.writeValueAsString(notification));

        for (WebSocketSession session : sessions) {
            try {
                session.sendMessage(message);
            } catch (IOException e) {
                sessions.remove(session);
                log.info("WebSocket observer removed (total {})", sessions.size());
            }
        }
    }
}
