package pt.isec.pd.quizarena.rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;

// Callback interface implemented by the RMI observer application
public interface QuizArenaEventObserver extends Remote {
    void onEvent(String eventType, String userEmail, String timestamp,
                 String outcome, String details) throws RemoteException;
}
