package pt.isec.pd.quizarena.events;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

// Registers the WebSocket endpoint ws://localhost:8080/ws/events
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final WebSocketEventChannel webSocketEventChannel;

    @Autowired
    public WebSocketConfig(WebSocketEventChannel webSocketEventChannel) {
        this.webSocketEventChannel = webSocketEventChannel;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(webSocketEventChannel, "/ws/events").setAllowedOrigins("*");
    }
}
