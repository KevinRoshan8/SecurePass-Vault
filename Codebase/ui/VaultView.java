package ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import services.VaultService;
import storage.Credential;

import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Set;

public class VaultView extends VBox {

    private final VaultService vaultService;
    private final Stage stageOwner;

    private TextField searchField;
    private final ComboBox<String> categories = new ComboBox<>();
    private TableView<Credential> table;
    private FilteredList<Credential> filteredCredentials;
    private final Set<Credential> revealedCredentials = new HashSet<>();

    public VaultView(VaultService vaultService, Stage stageOwner) {
        this.vaultService = vaultService;
        this.stageOwner = stageOwner;

        setPadding(new Insets(28));
        setSpacing(20);
        setStyle(AppStyles.ROOT_STYLE);

        initUI();
    }

    private void initUI() {
        // Top Header
        HBox headerBox = new HBox();
        headerBox.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(4);
        Label title = AppStyles.createTitle("Credential Vault");
        Label subtitle = AppStyles.createSubtitle("Manage, edit, and organize your encrypted passwords");
        titleBox.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addBtn = new Button("+ Add Credential");
        addBtn.setStyle(AppStyles.PRIMARY_BTN);
        addBtn.setOnAction(e -> handleAddCredential());

        headerBox.getChildren().addAll(titleBox, spacer, addBtn);

        // Filter / Search Toolbar
        HBox toolbar = new HBox(12);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        searchField = new TextField();
        searchField.setPromptText("🔍 Search by website, username, or category...");
        searchField.setStyle(AppStyles.FIELD_STYLE);
        searchField.setPrefWidth(350);
        searchField.textProperty().addListener((obs, oldV, newV) -> filterTable(newV));

        categories.setPromptText("All categories");
        categories.setAccessibleText("Filter credentials by category");
        categories.setOnShowing(event -> {
            var choices = vaultService.search("").stream().map(Credential::getCategory)
                    .filter(java.util.Objects::nonNull).distinct().sorted().toList();
            String selected = categories.getValue();
            categories.getItems().setAll("All categories");
            categories.getItems().addAll(choices);
            categories.setValue(choices.contains(selected == null ? "" : selected) ? selected : "All categories");
        });
        categories.setOnAction(event -> filterTable(searchField.getText()));
        toolbar.getChildren().addAll(AppStyles.createSubtitle("Category"), categories);

        // Table Setup
        table = new TableView<>();
        table.setStyle(AppStyles.TABLE_VIEW_STYLE);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);

        filteredCredentials = new FilteredList<>(vaultService.getObservableCredentials(), p -> true);
        var sorted = new javafx.collections.transformation.SortedList<>(filteredCredentials);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        table.setPlaceholder(new Label("No credentials to show."));

        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

        // Column: Website
        TableColumn<Credential, String> websiteCol = new TableColumn<>("Website / App");
        websiteCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getWebsite()));
        websiteCol.setPrefWidth(160);

        // Column: Username
        TableColumn<Credential, String> usernameCol = new TableColumn<>("Username");
        usernameCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getUsername()));
        usernameCol.setPrefWidth(180);

        // Column: Category
        TableColumn<Credential, String> categoryCol = new TableColumn<>("Category");
        categoryCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getCategory()));
        categoryCol.setPrefWidth(110);

        // Column: Password
        TableColumn<Credential, String> passwordCol = new TableColumn<>("Password");
        passwordCol.setCellValueFactory(data -> {
            Credential cred = data.getValue();
            if (revealedCredentials.contains(cred)) {
                return new ReadOnlyStringWrapper(cred.getPassword());
            } else {
                return new ReadOnlyStringWrapper("••••••••••••");
            }
        });
        passwordCol.setPrefWidth(140);

        // Column: Modified Date
        TableColumn<Credential, String> modifiedCol = new TableColumn<>("Last Modified");
        modifiedCol.setCellValueFactory(data -> {
            if (data.getValue().getModifiedDate() != null) {
                return new ReadOnlyStringWrapper(data.getValue().getModifiedDate().format(dtf));
            }
            return new ReadOnlyStringWrapper("-");
        });
        modifiedCol.setPrefWidth(140);

        // Column: Actions (Eye, Copy, Edit, Delete)
        TableColumn<Credential, Credential> actionsCol = new TableColumn<>("Actions");
        actionsCol.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        actionsCol.setCellFactory(param -> new TableCell<>() {
            private final Button revealBtn = new Button("👁");
            private final Button copyBtn = new Button("📋");
            private final Button editBtn = new Button("✏");
            private final Button deleteBtn = new Button("🗑");
            private final HBox container = new HBox(6, revealBtn, copyBtn, editBtn, deleteBtn);

            {
                revealBtn.setAccessibleText("Reveal or hide password");
                editBtn.setAccessibleText("Edit credential");
                deleteBtn.setAccessibleText("Delete credential");
                copyBtn.setAccessibleText("Copy password");
                for (var button : java.util.List.of(revealBtn, editBtn, deleteBtn, copyBtn))
                    button.setTooltip(new Tooltip(button.getAccessibleText()));
                container.setAlignment(Pos.CENTER);
                revealBtn.setStyle(AppStyles.SECONDARY_BTN + " -fx-padding: 4 8; -fx-font-size: 12px;");
                copyBtn.setStyle(AppStyles.SECONDARY_BTN + " -fx-padding: 4 8; -fx-font-size: 12px;");
                editBtn.setStyle(AppStyles.SECONDARY_BTN + " -fx-padding: 4 8; -fx-font-size: 12px;");
                deleteBtn.setStyle(AppStyles.DANGER_BTN + " -fx-padding: 4 8; -fx-font-size: 12px;");

                revealBtn.setOnAction(e -> {
                    Credential item = getItem();
                    if (item != null) {
                        if (revealedCredentials.contains(item)) {
                            revealedCredentials.remove(item);
                        } else {
                            revealedCredentials.add(item);
                        }
                        table.refresh();
                    }
                });

                copyBtn.setOnAction(e -> {
                    Credential item = getItem();
                    if (item != null) {
                        SensitiveClipboard.copy(item.getPassword());
                        
                        Tooltip tooltip = new Tooltip("Copied to clipboard!");
                        tooltip.show(copyBtn, stageOwner.getX() + copyBtn.getLayoutX(), stageOwner.getY() + copyBtn.getLayoutY());
                        new Thread(() -> {
                            try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
                            javafx.application.Platform.runLater(tooltip::hide);
                        }).start();
                    }
                });

                editBtn.setOnAction(e -> {
                    Credential item = getItem();
                    if (item != null) {
                        handleEditCredential(item);
                    }
                });

                deleteBtn.setOnAction(e -> {
                    Credential item = getItem();
                    if (item != null) {
                        handleDeleteCredential(item);
                    }
                });
            }

            @Override
            protected void updateItem(Credential item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    setGraphic(container);
                }
            }
        });
        actionsCol.setPrefWidth(160);

        table.getColumns().setAll(java.util.List.of(websiteCol, usernameCol, categoryCol, passwordCol, modifiedCol, actionsCol));

        Label details = AppStyles.createHeader("Select a credential");
        Label account = AppStyles.createSubtitle("");
        Button copyUser = new Button("Copy username");
        copyUser.setDisable(true);
        copyUser.setOnAction(event -> SensitiveClipboard.copy(table.getSelectionModel().getSelectedItem().getUsername()));
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            details.setText(selected == null ? "Select a credential" : selected.getWebsite());
            account.setText(selected == null ? "" : selected.getUsername() + "   •   " + selected.getCategory());
            copyUser.setDisable(selected == null);
        });
        VBox summary = new VBox(6, details, account);
        HBox.setHgrow(summary, Priority.ALWAYS);
        HBox detailPanel = new HBox(12, summary, copyUser);
        detailPanel.setPadding(new Insets(16));
        detailPanel.setStyle(AppStyles.CARD_STYLE);
        detailPanel.setAlignment(Pos.CENTER_LEFT);
        getChildren().addAll(headerBox, toolbar, table, detailPanel);
    }

    public void showAndHighlightCredential(Credential target) {
        if (target == null) return;
        categories.setValue("All categories");
        searchField.clear();
        table.getSelectionModel().select(target);
        table.scrollTo(target);
    }

    private void filterTable(String query) {
        String q = query == null ? "" : query.strip().toLowerCase(java.util.Locale.ROOT);
        String category = categories.getValue();
        filteredCredentials.setPredicate(c -> (category == null || category.equals("All categories") || category.equals(c.getCategory()))
                && (c.getWebsite().toLowerCase(java.util.Locale.ROOT).contains(q) ||
                    c.getUsername().toLowerCase(java.util.Locale.ROOT).contains(q) ||
                    java.util.Objects.toString(c.getCategory(), "").toLowerCase(java.util.Locale.ROOT).contains(q)));
    }

    void search(String query) { searchField.setText(query); }

    void handleAddCredential() {
        CredentialDialog dialog = new CredentialDialog(stageOwner, null, -1);
        Credential created = dialog.showAndGetResult();
        if (created != null) {
            try {
                vaultService.addCredential(created);
            } catch (Exception e) {
                showError("Failed to add credential: " + e.getMessage());
            }
        }
    }

    private void handleEditCredential(Credential cred) {

        CredentialDialog dialog = new CredentialDialog(stageOwner, cred, -1);
        Credential updated = dialog.showAndGetResult();
        if (updated != null) {
            try {
                vaultService.updateCredential(cred.getId(), updated.getPassword(), updated.getCategory());
            } catch (Exception e) {
                showError("Failed to update credential: " + e.getMessage());
            }
        }
    }

    private void handleDeleteCredential(Credential cred) {

        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Are you sure you want to delete credential for '" + cred.getWebsite() + "' (" + cred.getUsername() + ")?",
                ButtonType.YES, ButtonType.NO
        );
        confirm.setTitle("Confirm Delete");
        confirm.initOwner(stageOwner);

        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.YES) {
                try {
                    vaultService.deleteCredential(cred.getId());
                } catch (Exception e) {
                    showError("Failed to delete credential: " + e.getMessage());
                }
            }
        });
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.initOwner(stageOwner);
        alert.showAndWait();
    }
}
