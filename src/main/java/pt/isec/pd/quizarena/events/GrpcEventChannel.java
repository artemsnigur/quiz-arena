package pt.isec.pd.quizarena.events;

import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.grpc.server.service.GrpcService;
import pt.isec.pd.quizarena.grpc.EventMessage;
import pt.isec.pd.quizarena.grpc.EventStreamServiceGrpc;
import pt.isec.pd.quizarena.grpc.SubscribeRequest;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// gRPC server-side streaming: SubscribeEvents never completes the stream,
// it keeps the StreamObserver and sends one EventMessage per event.
// EventStreamServiceGrpc, EventMessage and SubscribeRequest are generated from src/main/proto.
@GrpcService
public class GrpcEventChannel extends EventStreamServiceGrpc.EventStreamServiceImplBase implements EventChannel {

    private static final Logger log = LoggerFactory.getLogger(GrpcEventChannel.class);

    private final List<StreamObserver<EventMessage>> subscribers = new CopyOnWriteArrayList<>();

    @Override
    public void subscribeEvents(SubscribeRequest request, StreamObserver<EventMessage> responseObserver) {
        // called when the client cancels or the connection is lost
        ServerCallStreamObserver<EventMessage> serverObserver = (ServerCallStreamObserver<EventMessage>) responseObserver;
        serverObserver.setOnCancelHandler(() -> {
            subscribers.remove(responseObserver);
            log.info("gRPC observer cancelled (total {})", subscribers.size());
        });

        subscribers.add(responseObserver);
        log.info("gRPC observer subscribed (total {})", subscribers.size());
    }

    @Override
    public void publish(DomainEvent event) {
        EventMessage message = EventMessage.newBuilder()
                .setEventType(event.eventType())
                .setUserEmail(event.userEmail())
                .setTimestamp(event.timestamp())
                .setOutcome(event.outcome())
                .setDetails(event.details())
                .build();

        for (StreamObserver<EventMessage> observer : subscribers) {
            try {
                observer.onNext(message);
            } catch (Exception e) {
                subscribers.remove(observer);
                log.info("gRPC observer removed (total {})", subscribers.size());
            }
        }
    }
}
