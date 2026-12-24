package pt.isec.pd.quizarena.rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;

// Remote service of the API where observers register and unregister
public interface QuizArenaEventRegistry extends Remote {
    void registerObserver(QuizArenaEventObserver observer) throws RemoteException;
    void unregisterObserver(QuizArenaEventObserver observer) throws RemoteException;
}
