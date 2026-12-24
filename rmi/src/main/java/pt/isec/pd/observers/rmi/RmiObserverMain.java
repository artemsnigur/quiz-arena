package pt.isec.pd.observers.rmi;

import pt.isec.pd.quizarena.rmi.QuizArenaEventObserver;
import pt.isec.pd.quizarena.rmi.QuizArenaEventRegistry;

import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

// Remote callback object (like TemperatureMonitor in PD-9): registers itself in the RMI service
// of the API and prints the events that the API sends by calling onEvent()
public class RmiObserverMain extends UnicastRemoteObject implements QuizArenaEventObserver {

    public RmiObserverMain() throws RemoteException {
        super();
    }

    @Override
    public void onEvent(String eventType, String userEmail, String timestamp, String outcome, String details) {
        System.out.printf("[RMI EVENT] %s | %s | user=%s | outcome=%s | %s%n",
                timestamp, eventType, userEmail, outcome, details);
    }

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 1099;

        try {
            RmiObserverMain observer = new RmiObserverMain();

            Registry registry = LocateRegistry.getRegistry(host, port);
            QuizArenaEventRegistry service = (QuizArenaEventRegistry) registry.lookup("QuizArenaEventService");
            service.registerObserver(observer);
            System.out.println("[RMI Observer] Registered in QuizArenaEventService. Waiting for events...");

            // Ctrl+C: unregister before the program ends
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    service.unregisterObserver(observer);
                } catch (Exception ignored) {
                }
            }));

            Thread.currentThread().join(); // wait forever: events arrive in RMI threads
        } catch (Exception e) {
            System.err.println("[RMI Observer] Error: " + e.getMessage());
            System.exit(1);
        }
    }
}
