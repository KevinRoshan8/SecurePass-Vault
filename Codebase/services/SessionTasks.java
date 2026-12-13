package services;

import authentication.Session;
import javafx.concurrent.Task;
import javafx.concurrent.WorkerStateEvent;
import java.util.concurrent.Callable;

/** Binds work to its originating session, never the next account to sign in. */
final class SessionTasks {
    static <T> Task<T> bind(Session owner, Callable<T> work) {
        if (owner == null) throw new IllegalStateException("Vault locked.");
        Task<T> task = new Task<>() {
            @Override protected T call() throws Exception {
                owner.getSessionKey();
                T result = work.call();
                owner.getSessionKey();
                return result;
            }
        };
        Runnable cancel = () -> task.cancel(true);
        owner.onLock(cancel);
        task.addEventHandler(WorkerStateEvent.ANY, event -> {
            if (task.isDone()) owner.removeOnLock(cancel);
        });
        return task;
    }
}
