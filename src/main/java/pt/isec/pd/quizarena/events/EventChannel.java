package pt.isec.pd.quizarena.events;

// Implemented by each technology (TCP, RMI, gRPC, WebSocket)
public interface EventChannel {
    void publish(DomainEvent event);
}
