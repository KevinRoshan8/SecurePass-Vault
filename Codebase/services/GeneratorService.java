package services;

import generator.PersonalizedPasswordGenerator;
import javafx.concurrent.Task;
import models.PasswordResult;

import java.util.List;

public class GeneratorService {

    private final PersonalizedPasswordGenerator generator = new PersonalizedPasswordGenerator();

    public Task<PasswordResult> generatePasswordTask(int length, List<String> preferredWords, List<String> groups) {
        return SessionTasks.bind(AppState.getInstance().getCurrentSession(), () -> {
            return generator.generatePassword(length, preferredWords, groups);
        });
    }
}
