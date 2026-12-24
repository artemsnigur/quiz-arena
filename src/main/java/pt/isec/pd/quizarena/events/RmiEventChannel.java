package pt.isec.pd.quizarena.events;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import pt.isec.pd.quizarena.rmi.QuizArenaEventObserver;
import pt.isec.pd.quizarena.rmi.QuizArenaEventRegistry;

import java.rmi.NoSuchObjectException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// Java RMI with callback (like TemperatureSensorServer in PD-9): observers register their
// remote object here, and on each event the API calls onEvent() on every one of them
@Component
public class RmiEventChannel extends UnicastRemoteObject implements QuizArenaEventRegistry, EventChannel {

    private static final Logger log = LoggerFactory.getLogger(RmiEventChannel.class);
    public static final String SERVICE_NAME = "QuizArenaEventService";

    @Value("${events.rmi.port}")
    private int port;

    private final List<QuizArenaEventObserver> observers = new CopyOnWriteArrayList<>();
    private Registry registry;

    public RmiEventChannel() throws RemoteException {
        super(); // exports this object, so it can receive remote calls
    }

    @PostConstruct
    public void start() throws RemoteException {
        registry = LocateRegistry.createRegistry(port);
        registry.rebind(SERVICE_NAME, this);
        log.info("RMI service '{}' on port {}", SERVICE_NAME, port);
    }

    @Override
    public void registerObserver(QuizArenaEventObserver observer) {
        observers.add(observer);
        log.info("RMI observer registered (total {})", observers.size());
    }

    @Override
    public void unregisterObserver(QuizArenaEventObserver observer) {
        observers.remove(observer);
        log.info("RMI observer unregistered (total {})", observers.size());
    }

    @Override
    public void publish(DomainEvent event) {
        for (QuizArenaEventObserver observer : observers) {
            try {
                observer.onEvent(event.eventType(), event.userEmail(), event.timestamp(),
                        event.outcome(), event.details());
            } catch (RemoteException e) {
                observers.remove(observer); // observer closed or unreachable
                log.info("RMI observer removed (total {})", observers.size());
            }
        }
    }

    @PreDestroy
    public void stop() throws NoSuchObjectException {
        UnicastRemoteObject.unexportObject(this, true);
        UnicastRemoteObject.unexportObject(registry, true);
    }
}
