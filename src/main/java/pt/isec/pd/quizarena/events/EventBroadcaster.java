package pt.isec.pd.quizarena.events;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// One place that sends an event to all channels, so services do not know about TCP/RMI/gRPC/WebSocket.
// Spring injects every bean that implements EventChannel into the list.
@Service
public class EventBroadcaster {

    private static final Logger log = LoggerFactory.getLogger(EventBroadcaster.class);

    private final List<EventChannel> channels;

    // One thread: the HTTP request does not wait for slow observers, and events keep their order
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Autowired
    public EventBroadcaster(List<EventChannel> channels) {
        this.channels = channels;
    }

    public void broadcast(String eventType, String userEmail, String outcome, String details) {
        DomainEvent event = DomainEvent.of(eventType, userEmail, outcome, details);
        executor.execute(() -> send(event));
    }

    private void send(DomainEvent event) {
        log.info("Event {} user={} outcome={}", event.eventType(), event.userEmail(), event.outcome());
        for (EventChannel channel : channels) {
            try {
                channel.publish(event);
            } catch (Exception e) {
                // an error in one channel must not stop the others
                log.error("Error in {}", channel.getClass().getSimpleName(), e);
            }
        }
    }

    @PreDestroy
    public void stop() {
        executor.shutdown();
    }
}
