package services;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import storage.Credential;
import storage.VaultManager;

import java.io.IOException;
import java.util.List;

public class VaultService {

    private final ObservableList<Credential> observableCredentials = FXCollections.observableArrayList();

    public ObservableList<Credential> getObservableCredentials() {
        refresh();
        return FXCollections.unmodifiableObservableList(observableCredentials);
    }

    public void refresh() {
        VaultManager vm = AppState.getInstance().getVaultManager();
        if (vm != null) {
            List<Credential> list = vm.getCredentials();
            observableCredentials.setAll(list);
        } else {
            observableCredentials.clear();
        }
    }

    public List<Credential> search(String query) {
        VaultManager vm = AppState.getInstance().getVaultManager();
        if (vm == null) return List.of();
        return vm.searchCredentials(query);
    }

    public void addCredential(Credential credential) throws IOException {
        VaultManager vm = AppState.getInstance().getVaultManager();
        if (vm == null) throw new IllegalStateException("No active vault session.");
        vm.addCredential(credential);
        refresh();
    }

    public void updateCredential(java.util.UUID id, String password, String category) throws IOException {
        VaultManager vm = AppState.getInstance().getVaultManager();
        if (vm == null) throw new IllegalStateException("No active vault session.");
        vm.updateCredential(id, password, category);
        refresh();
    }

    public void deleteCredential(java.util.UUID id) throws IOException {
        VaultManager vm = AppState.getInstance().getVaultManager();
        if (vm == null) throw new IllegalStateException("No active vault session.");
        vm.deleteCredential(id);
        refresh();
    }
}
