package ui;

import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import services.BackupService;
import storage.Credential;

import java.io.File;
import java.util.List;

public class BackupView extends ScrollPane {

    private final BackupService backupService;
    private final Stage stageOwner;

    private Label statusLabel;
    private ProgressIndicator progressIndicator;

    public BackupView(BackupService backupService, Stage stageOwner) {
        this.backupService = backupService;
        this.stageOwner = stageOwner;

        setFitToWidth(true);
        setStyle("-fx-background-color: " + AppStyles.BG_COLOR + "; -fx-background: " + AppStyles.BG_COLOR + ";");

        initUI();
    }

    private void initUI() {
        VBox contentBox = new VBox(24);
        contentBox.setPadding(new Insets(28));

        // Header
        VBox headerBox = new VBox(4);
        Label title = AppStyles.createTitle("Backup & Export Engine");
        Label subtitle = AppStyles.createSubtitle("Encrypted vault backups and multi-device portability (.spv format)");
        headerBox.getChildren().addAll(title, subtitle);

        // Status banner
        HBox statusBox = new HBox(12);
        statusBox.setAlignment(Pos.CENTER_LEFT);
        progressIndicator = new ProgressIndicator();
        progressIndicator.setPrefSize(20, 20);
        progressIndicator.setVisible(false);

        statusLabel = new Label();
        statusLabel.setStyle("-fx-text-fill: " + AppStyles.TEXT_PRIMARY + "; -fx-font-size: 14px;");
        statusBox.getChildren().addAll(progressIndicator, statusLabel);

        // Export Card
        VBox exportCard = new VBox(14);
        exportCard.setStyle(AppStyles.CARD_STYLE);
        exportCard.setPadding(new Insets(24));

        Label expTitle = AppStyles.createHeader("Export Vault Backup");
        Label expDesc = new Label("Creates an AES-256 encrypted backup archive file (.spv) containing all credentials and metadata.");
        expDesc.setWrapText(true);
        expDesc.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 13px;");

        Button exportBtn = new Button("📦 Choose Location & Export Vault");
        exportBtn.setStyle(AppStyles.PRIMARY_BTN);
        exportBtn.setOnAction(e -> handleExport());

        exportCard.getChildren().addAll(expTitle, expDesc, exportBtn);

        // Import Card
        VBox importCard = new VBox(14);
        importCard.setStyle(AppStyles.CARD_STYLE);
        importCard.setPadding(new Insets(24));

        Label impTitle = AppStyles.createHeader("Import Vault Backup");
        Label impDesc = new Label("Restores credentials from a SecurePass Vault backup (.spv). Requires the original master password of that backup.");
        impDesc.setWrapText(true);
        impDesc.setStyle("-fx-text-fill: " + AppStyles.TEXT_SECONDARY + "; -fx-font-size: 13px;");

        Button importBtn = new Button("📥 Select .spv File & Import");
        importBtn.setStyle(AppStyles.SECONDARY_BTN);
        importBtn.setOnAction(e -> handleImport());

        importCard.getChildren().addAll(impTitle, impDesc, importBtn);

        contentBox.getChildren().addAll(headerBox, statusBox, exportCard, importCard);
        setContent(contentBox);
    }

    private void handleExport() {
        FileChooser dc = new FileChooser();
        dc.setTitle("Save encrypted backup");
        dc.setInitialFileName("SecurePassVault_Backup.spv");
        dc.getExtensionFilters().add(new FileChooser.ExtensionFilter("SecurePass backup", "*.spv"));
        File selectedFolder = dc.showSaveDialog(stageOwner);
        if (selectedFolder == null) return;

        progressIndicator.setVisible(true);
        setStatus("Exporting encrypted vault backup...", AppStyles.TEXT_PRIMARY);

        Task<Boolean> task = backupService.exportVaultTask(selectedFolder);

        task.setOnSucceeded(e -> {
            progressIndicator.setVisible(false);
            setStatus("✓ Vault exported successfully to " + selectedFolder.getAbsolutePath(), AppStyles.SUCCESS_COLOR);
        });

        task.setOnFailed(e -> {
            progressIndicator.setVisible(false);
            setStatus("Export failed: " + task.getException().getMessage(), AppStyles.DANGER_COLOR);
        });

        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    private void handleImport() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select SecurePass Backup File (.spv)");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("SecurePass Backup (*.spv)", "*.spv"));
        File selectedFile = fc.showOpenDialog(stageOwner);
        if (selectedFile == null) return;

        // Prompt user for master password of the backup
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Replace vault from backup");
        dialog.setHeaderText("This replaces every credential in the open vault.");
        PasswordField password = new PasswordField();
        password.setPromptText("Backup master password");
        dialog.getDialogPane().setContent(password);
        ButtonType restore = new ButtonType("Replace credentials", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, restore);
        dialog.setResultConverter(button -> button == restore ? password.getText() : null);
        dialog.initOwner(stageOwner);

        dialog.showAndWait().ifPresent(masterPassword -> {
            if (masterPassword.isBlank()) return;

            progressIndicator.setVisible(true);
            setStatus("Decrypting and importing vault records...", AppStyles.TEXT_PRIMARY);

            Task<List<Credential>> task = backupService.importVaultTask(selectedFile, masterPassword);

            task.setOnSucceeded(e -> {
                progressIndicator.setVisible(false);
                List<Credential> imported = task.getValue();
                setStatus(String.format("✓ Successfully imported %d credentials from backup!", imported.size()), AppStyles.SUCCESS_COLOR);
            });

            task.setOnFailed(e -> {
                progressIndicator.setVisible(false);
                setStatus("Import failed: Invalid master password or corrupted backup file.", AppStyles.DANGER_COLOR);
            });

            Thread t = new Thread(task);
            t.setDaemon(true);
            t.start();
        });
    }

    private void setStatus(String text, String colorHex) {
        statusLabel.setText(text);
        statusLabel.setStyle("-fx-text-fill: " + colorHex + "; -fx-font-size: 14px; -fx-font-weight: bold;");
    }
}
