package pt.isec.pd.observers.grpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.stub.StreamObserver;
import pt.isec.pd.quizarena.grpc.EventMessage;
import pt.isec.pd.quizarena.grpc.EventStreamServiceGrpc;
import pt.isec.pd.quizarena.grpc.SubscribeRequest;

import java.util.concurrent.CountDownLatch;

// Subscribes to the gRPC event stream of the API and prints each message as it arrives.
// The classes of pt.isec.pd.quizarena.grpc are generated from src/main/proto.
public class GrpcObserverMain {
    public static void main(String[] args) throws InterruptedException {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 9090;

        ManagedChannel channel = ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .build();
        CountDownLatch streamEnded = new CountDownLatch(1);

        System.out.printf("[gRPC Observer] Subscribing to %s:%d...%n", host, port);
        // Asynchronous stub: onNext is called in a gRPC thread for every event
        EventStreamServiceGrpc.newStub(channel).subscribeEvents(SubscribeRequest.newBuilder().build(),
                new StreamObserver<>() {
                    @Override
                    public void onNext(EventMessage msg) {
                        System.out.printf("[gRPC EVENT] %s | %s | user=%s | outcome=%s | %s%n",
                                msg.getTimestamp(), msg.getEventType(), msg.getUserEmail(),
                                msg.getOutcome(), msg.getDetails());
                    }

                    @Override
                    public void onError(Throwable t) {
                        System.err.println("[gRPC Observer] Stream error: " + t.getMessage());
                        streamEnded.countDown();
                    }

                    @Override
                    public void onCompleted() {
                        System.out.println("[gRPC Observer] Stream closed by the server.");
                        streamEnded.countDown();
                    }
                });

        streamEnded.await(); // keeps main alive while the stream is open
        channel.shutdown();
    }
}
