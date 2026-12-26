package com.eventplanner.client.boundary;

import com.eventplanner.client.control.EventPlannerClient;
import com.eventplanner.client.control.ServerResponseListener;
import com.eventplanner.common.entity.ContactDetails;
import com.eventplanner.common.entity.ServiceType;
import com.eventplanner.common.entity.Vendor;
import com.eventplanner.common.entity.VendorStatus;
import com.eventplanner.common.protocol.Message;
import com.eventplanner.common.validation.ContactField;
import com.eventplanner.common.validation.ContactValidator;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Boundary: the vendor management screen.
 *
 * <ol>
 *   <li>Shows the vendor list received from the server (search + filter by type / status).</li>
 *   <li>The user selects a vendor and edits its contact details (validated while typing).</li>
 *   <li>"Send update" sends an UPDATE_VENDOR_CONTACT request to the server.</li>
 *   <li>After the server confirms, the list is reloaded from the server and the updated row is highlighted.</li>
 * </ol>
 * Server messages arrive through {@link ServerResponseListener} (always on the JavaFX thread).
 */
public class VendorManagementController implements ServerResponseListener {

    private static final Duration SERVER_TIMEOUT = Duration.seconds(10);
    private static final Duration HIGHLIGHT_DURATION = Duration.seconds(4);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private static final String ROW_UPDATED = "row-updated";
    private static final String ROW_BLOCKED = "row-blocked";
    private static final String FIELD_INVALID = "field-invalid";
    private static final String ALL_TYPES = "כל סוגי השירות";
    private static final String ALL_STATUSES = "כל הסטטוסים";

    private enum StatusKind { INFO, SUCCESS, ERROR }

    // ------------------------------------------------------------------ FXML controls

    @FXML private BorderPane root;
    @FXML private Region connectionDot;
    @FXML private Label connectionLabel;
    @FXML private Button reconnectButton;
    @FXML private Button refreshButton;

    @FXML private TextField searchField;
    @FXML private ComboBox<FilterOption<ServiceType>> typeFilter;
    @FXML private ComboBox<FilterOption<VendorStatus>> statusFilter;
    @FXML private Button clearFiltersButton;
    @FXML private TableView<Vendor> vendorTable;
    @FXML private TableColumn<Vendor, Integer> idColumn;
    @FXML private TableColumn<Vendor, Vendor> nameColumn;
    @FXML private TableColumn<Vendor, VendorStatus> statusColumn;
    @FXML private TableColumn<Vendor, Vendor> contactColumn;
    @FXML private Label countLabel;

    @FXML private VBox noSelectionBox;
    @FXML private VBox editorBox;
    @FXML private Label vendorNameLabel;
    @FXML private Label statusBadge;
    @FXML private Label sponsoredBadge;
    @FXML private Label idValueLabel;
    @FXML private Label typesValueLabel;
    @FXML private Label cityValueLabel;
    @FXML private Label ratingValueLabel;

    @FXML private TextField contactNameField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private TextField addressField;
    @FXML private Label contactNameError;
    @FXML private Label phoneError;
    @FXML private Label emailError;
    @FXML private Label addressError;
    @FXML private Label dirtyLabel;
    @FXML private Button saveButton;
    @FXML private Button revertButton;
    @FXML private HBox savingBox;

    @FXML private Label statusLabel;
    @FXML private Label lastUpdatedLabel;

    // ------------------------------------------------------------------ state

    private final EventPlannerClient client = EventPlannerClient.getInstance();
    private final ObservableList<Vendor> vendors = FXCollections.observableArrayList();
    private final FilteredList<Vendor> filteredVendors = new FilteredList<>(vendors, vendor -> true);
    private final Map<ContactField, TextField> fieldInputs = new EnumMap<>(ContactField.class);
    private final Map<ContactField, Label> fieldErrors = new EnumMap<>(ContactField.class);
    private final Label tablePlaceholder = new Label();
    private final PauseTransition serverTimeout = new PauseTransition(SERVER_TIMEOUT);
    private final PauseTransition highlightTimer = new PauseTransition(HIGHLIGHT_DURATION);

    /** The vendor shown in the editor, exactly as last received from the server. */
    private Vendor currentVendor;
    private boolean connected;
    private boolean loading;
    private boolean saving;
    private boolean showAllErrors;
    private boolean suppressSelectionEvents;
    private boolean populatingForm;
    private boolean connectionLostDialogShown;
    private int pendingUpdateVendorId = -1;
    private int highlightedVendorId = -1;

    // ------------------------------------------------------------------ initialisation

    @FXML
    private void initialize() {
        fieldInputs.put(ContactField.CONTACT_NAME, contactNameField);
        fieldInputs.put(ContactField.PHONE, phoneField);
        fieldInputs.put(ContactField.EMAIL, emailField);
        fieldInputs.put(ContactField.ADDRESS, addressField);
        fieldErrors.put(ContactField.CONTACT_NAME, contactNameError);
        fieldErrors.put(ContactField.PHONE, phoneError);
        fieldErrors.put(ContactField.EMAIL, emailError);
        fieldErrors.put(ContactField.ADDRESS, addressError);

        setupTable();
        setupFilters();
        setupForm();
        setupKeyboardShortcuts();

        // Dialogs may not be opened from inside an animation callback, so defer to the next pulse.
        serverTimeout.setOnFinished(event -> Platform.runLater(this::onServerTimeout));
        highlightTimer.setOnFinished(event -> {
            highlightedVendorId = -1;
            vendorTable.refresh();
        });

        client.addListener(this);
        showVendor(null);
        setSaving(false);
        setConnected(client.isConnected());
        setStatus("מחובר לשרת " + client.getHost() + ":" + client.getPort(), StatusKind.INFO);
        requestVendors();
    }

    private void setupTable() {
        idColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getId()));
        statusColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getStatus()));
        nameColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue()));
        nameColumn.setComparator(Comparator.comparing(Vendor::getName));
        contactColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue()));
        contactColumn.setComparator(Comparator.comparing(vendor -> vendor.getContact().getContactName()));

        // Vendor column: name (+ sponsored badge, Req 4.11) / service types · city
        nameColumn.setCellFactory(column -> new TableCell<Vendor, Vendor>() {
            private final Label name = cellLabel("cell-title");
            private final Label sponsored = cellLabel("badge", "badge-sponsored", "badge-small");
            private final HBox firstLine = new HBox(6, name, sponsored);
            private final Label details = cellLabel("cell-muted");
            private final VBox lines = new VBox(3, firstLine, details);

            {
                sponsored.setText("★ ממומן");
                firstLine.setAlignment(Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(Vendor vendor, boolean empty) {
                super.updateItem(vendor, empty);
                setText(null);
                if (empty || vendor == null) {
                    setGraphic(null);
                    return;
                }
                name.setText(vendor.getName());
                sponsored.setVisible(vendor.isSponsored());
                sponsored.setManaged(vendor.isSponsored());
                details.setText(vendor.getServiceTypesDisplay() + "  ·  " + vendor.getCity());
                setGraphic(lines);
            }
        });

        // Contact column: every editable field, so any update is visible in the list (requirement iv)
        contactColumn.setCellFactory(column -> new TableCell<Vendor, Vendor>() {
            private final Label person = cellLabel("cell-title");
            private final Label phone = cellLabel("cell-text");
            private final Label email = cellLabel("cell-text");
            private final HBox secondLine = new HBox(16, phone, email);
            private final Label address = cellLabel("cell-muted");
            private final VBox lines = new VBox(3, person, secondLine, address);

            {
                secondLine.setAlignment(Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(Vendor vendor, boolean empty) {
                super.updateItem(vendor, empty);
                setText(null);
                if (empty || vendor == null) {
                    setGraphic(null);
                    return;
                }
                ContactDetails contact = vendor.getContact();
                person.setText(contact.getContactName());
                phone.setText(contact.getPhone());
                email.setText(contact.getEmail());
                boolean hasAddress = !contact.getAddress().isBlank();
                address.setText(hasAddress ? contact.getAddress() : "");
                address.setVisible(hasAddress);
                address.setManaged(hasAddress);
                setGraphic(lines);
            }
        });

        statusColumn.setCellFactory(column -> new TableCell<Vendor, VendorStatus>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(VendorStatus status, boolean empty) {
                super.updateItem(status, empty);
                setText(null);
                if (empty || status == null) {
                    setGraphic(null);
                } else {
                    badge.setText(status.getDisplayName());
                    badge.getStyleClass().setAll("label", "badge", statusStyleClass(status));
                    setGraphic(badge);
                }
            }
        });
        vendorTable.setRowFactory(table -> new TableRow<Vendor>() {
            @Override
            protected void updateItem(Vendor vendor, boolean empty) {
                super.updateItem(vendor, empty);
                getStyleClass().removeAll(ROW_UPDATED, ROW_BLOCKED);
                if (!empty && vendor != null) {
                    if (vendor.getId() == highlightedVendorId) {
                        getStyleClass().add(ROW_UPDATED);
                    }
                    if (vendor.getStatus() == VendorStatus.BLOCKED) {
                        getStyleClass().add(ROW_BLOCKED);
                    }
                }
            }
        });

        SortedList<Vendor> sortedVendors = new SortedList<>(filteredVendors);
        sortedVendors.comparatorProperty().bind(vendorTable.comparatorProperty());
        vendorTable.setItems(sortedVendors);
        // Columns always fill the table width - no horizontal scrollbar, nothing cut off.
        vendorTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        vendorTable.getSortOrder().add(idColumn);
        vendorTable.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        vendorTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldVendor, newVendor) -> onSelectionChanged(newVendor));

        tablePlaceholder.getStyleClass().add("table-placeholder");
        tablePlaceholder.setWrapText(true);
        vendorTable.setPlaceholder(tablePlaceholder);
    }

    private static Label cellLabel(String... styleClasses) {
        Label label = new Label();
        label.getStyleClass().addAll(styleClasses);
        return label;
    }

    private void setupFilters() {
        typeFilter.getItems().setAll(filterOptions(ALL_TYPES, ServiceType.values(), ServiceType::getDisplayName));
        typeFilter.getSelectionModel().selectFirst();
        statusFilter.getItems().setAll(filterOptions(ALL_STATUSES, VendorStatus.values(), VendorStatus::getDisplayName));
        statusFilter.getSelectionModel().selectFirst();

        searchField.textProperty().addListener((observable, oldText, newText) -> applyFilters());
        typeFilter.valueProperty().addListener((observable, oldType, newType) -> applyFilters());
        statusFilter.valueProperty().addListener((observable, oldStatus, newStatus) -> applyFilters());
    }

    /** "All" entry first, then one entry per enum value. */
    private static <T> List<FilterOption<T>> filterOptions(String allLabel, T[] values, Function<T, String> label) {
        List<FilterOption<T>> options = new ArrayList<>();
        options.add(new FilterOption<>(null, allLabel));
        for (T value : values) {
            options.add(new FilterOption<>(value, label.apply(value)));
        }
        return options;
    }

    private void setupForm() {
        phoneField.setNodeOrientation(NodeOrientation.LEFT_TO_RIGHT);
        emailField.setNodeOrientation(NodeOrientation.LEFT_TO_RIGHT);
        sponsoredBadge.getStyleClass().add("badge-sponsored");
        for (TextField input : fieldInputs.values()) {
            input.textProperty().addListener((observable, oldText, newText) -> {
                if (!populatingForm) {
                    updateFormState();
                }
            });
            // Enter inside a contact field sends the update.
            input.setOnAction(event -> onSave());
        }
    }

    private void setupKeyboardShortcuts() {
        root.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (oldScene != null) {
                oldScene.getAccelerators().clear();
            }
            if (newScene != null) {
                registerShortcuts(newScene);
            }
        });
        if (root.getScene() != null) {
            registerShortcuts(root.getScene());
        }
    }

    private void registerShortcuts(Scene scene) {
        // SHORTCUT = Ctrl on Windows/Linux and Cmd on macOS; Ctrl is added so Ctrl+S also works on a Mac.
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.S, KeyCombination.SHORTCUT_DOWN), this::onSave);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN), this::onSave);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.F5), this::onRefresh);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.R, KeyCombination.SHORTCUT_DOWN), this::onRefresh);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.R, KeyCombination.CONTROL_DOWN), this::onRefresh);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.F, KeyCombination.SHORTCUT_DOWN), () -> {
            searchField.requestFocus();
            searchField.selectAll();
        });
    }

    // ------------------------------------------------------------------ user actions
    @FXML
    private void onOpenNegotiation() {
        SceneNavigator.showNegotiationScreen();
    }
    @FXML
    private void onOpenVendorApproval() {
        SceneNavigator.showAdminVendorsScreen();
    }
    @FXML
    private void onOpenGuestManagement() {
        SceneNavigator.showGuestManagementScreen();
    }
    @FXML
    private void onOpenGuestPortal() {
        SceneNavigator.showGuestPortalScreen();
    }
    @FXML
    private void onRefresh() {
        if (!connected) {
            setStatus("אין חיבור לשרת – לחצו על \"התחברות מחדש\"", StatusKind.ERROR);
            return;
        }
        requestVendors();
    }

    @FXML
    private void onClearFilters() {
        searchField.clear();
        typeFilter.getSelectionModel().selectFirst();
        statusFilter.getSelectionModel().selectFirst();
        searchField.requestFocus();
    }

    @FXML
    private void onSave() {
        if (currentVendor == null || saving) {
            return;
        }
        showAllErrors = true;
        ContactDetails details = readForm();
        Map<ContactField, String> errors = ContactValidator.validate(details);
        updateFormState();
        if (!errors.isEmpty()) {
            focusFirstInvalidField(errors);
            setStatus("יש לתקן את השדות המסומנים באדום לפני השליחה", StatusKind.ERROR);
            return;
        }
        if (!isDirty()) {
            setStatus("לא בוצעו שינויים בפרטי הקשר", StatusKind.INFO);
            return;
        }
        if (!connected) {
            setStatus("אין חיבור לשרת – לא ניתן לשלוח את העדכון", StatusKind.ERROR);
            return;
        }
        try {
            client.requestContactUpdate(currentVendor.getId(), details);
        } catch (IOException e) {
            setStatus("שליחת העדכון לשרת נכשלה", StatusKind.ERROR);
            Dialogs.error("שליחת העדכון נכשלה", "לא ניתן היה לשלוח את הבקשה לשרת:\n" + e.getMessage());
            return;
        }
        pendingUpdateVendorId = currentVendor.getId();
        setSaving(true);
        serverTimeout.playFromStart();
        setStatus("שולח לשרת עדכון עבור \"" + currentVendor.getName() + "\"...", StatusKind.INFO);
    }

    @FXML
    private void onRevert() {
        if (currentVendor == null || saving) {
            return;
        }
        showAllErrors = false;
        populateForm(currentVendor.getContact());
        setStatus("השינויים בוטלו – מוצגים פרטי הקשר השמורים בשרת", StatusKind.INFO);
    }

    @FXML
    private void onReconnect() {
        String host = client.getHost();
        int port = client.getPort();
        reconnectButton.setDisable(true);
        setStatus("מתחבר מחדש לשרת " + host + ":" + port + "...", StatusKind.INFO);
        Task<Void> reconnectTask = new Task<>() {
            @Override
            protected Void call() throws Exception {
                client.connect(host, port);
                return null;
            }
        };
        reconnectTask.setOnSucceeded(event -> {
            reconnectButton.setDisable(false);
            connectionLostDialogShown = false;
            setConnected(true);
            setStatus("החיבור לשרת חודש", StatusKind.SUCCESS);
            requestVendors();
        });
        reconnectTask.setOnFailed(event -> {
            reconnectButton.setDisable(false);
            setStatus("ההתחברות מחדש נכשלה – ודאו שהשרת פועל ונסו שוב", StatusKind.ERROR);
        });
        Thread thread = new Thread(reconnectTask, "reconnect-to-server");
        thread.setDaemon(true);
        thread.start();
    }

    // ------------------------------------------------------------------ server events (JavaFX thread)

    @Override
    public void onServerMessage(Message message) {
        switch (message.getType()) {
            case VENDOR_LIST -> handleVendorList(message.getVendorList());
            case UPDATE_SUCCESS -> handleUpdateSuccess(message);
            case UPDATE_FAILED -> handleUpdateFailed(message);
            case ERROR -> handleServerError(message);
            default -> setStatus("התקבלה מהשרת הודעה לא צפויה: " + message.getType(), StatusKind.ERROR);
        }
    }

    @Override
    public void onConnectionLost(String reason) {
        boolean wasSaving = saving;
        loading = false;
        pendingUpdateVendorId = -1;
        serverTimeout.stop();
        setSaving(false);
        setConnected(false);
        updatePlaceholder();
        setStatus("החיבור לשרת נותק", StatusKind.ERROR);
        if (!connectionLostDialogShown) {
            connectionLostDialogShown = true;
            Dialogs.error("החיבור לשרת נותק",
                    reason
                            + (wasSaving ? "\nייתכן שהעדכון האחרון לא נשמר בשרת." : "")
                            + "\nהשינויים שבטופס נשמרו במסך. לאחר שהשרת יחזור לפעול לחצו על \"התחברות מחדש\".");
        }
    }

    /** VENDOR_LIST: replace the table content, keep the selection and any unsaved edits. */
    private void handleVendorList(List<Vendor> receivedVendors) {
        loading = false;
        stopTimeoutIfIdle();

        suppressSelectionEvents = true;
        try {
            vendors.setAll(receivedVendors);
        } finally {
            suppressSelectionEvents = false;
        }

        if (currentVendor != null) {
            Vendor fresh = findVendor(currentVendor.getId());
            if (fresh == null) {
                showVendor(null);
                setStatus("הספק שנבחר כבר אינו קיים במאגר", StatusKind.ERROR);
            } else if (isDirty() && !saving) {
                boolean changedOnServer = !fresh.getContact().equals(currentVendor.getContact());
                currentVendor = fresh;
                showVendorInfo(fresh);
                updateFormState();
                if (changedOnServer) {
                    setStatus("שימו לב: פרטי הקשר של ספק זה עודכנו בשרת בזמן שערכתם אותם", StatusKind.ERROR);
                }
            } else if (!saving) {
                showVendor(fresh);
            }
            selectInTable(fresh == null ? -1 : fresh.getId());
        }

        lastUpdatedLabel.setText(vendors.size() + " ספקים · עודכן מהשרת ב-" + LocalTime.now().format(TIME_FORMAT));
        updateCountLabel();
        updatePlaceholder();
    }

    /** UPDATE_SUCCESS: show the saved values, highlight the row and reload the list from the server. */
    private void handleUpdateSuccess(Message message) {
        Vendor updated = message.getVendor();
        if (updated == null) {
            handleServerError(Message.error("תשובת השרת לעדכון חסרה את פרטי הספק"));
            return;
        }
        boolean ownRequest = saving && updated.getId() == pendingUpdateVendorId;
        if (ownRequest) {
            pendingUpdateVendorId = -1;
            setSaving(false);
            stopTimeoutIfIdle();
        }

        replaceVendor(updated);
        if (currentVendor != null && currentVendor.getId() == updated.getId()) {
            if (ownRequest || !isDirty()) {
                showVendor(updated);
            } else {
                currentVendor = updated;
                showVendorInfo(updated);
                updateFormState();
            }
        }
        highlightVendor(updated.getId());

        String text = message.getText() != null && !message.getText().isBlank()
                ? message.getText()
                : "פרטי הקשר של \"" + updated.getName() + "\" עודכנו בהצלחה";
        setStatus("✓ " + text, StatusKind.SUCCESS);

        // Requirement iv: show the updated list as it is now stored on the server.
        requestVendors();
    }

    private void handleUpdateFailed(Message message) {
        if (saving) {
            pendingUpdateVendorId = -1;
            setSaving(false);
            stopTimeoutIfIdle();
        }
        String reason = message.getText() == null || message.getText().isBlank()
                ? "השרת דחה את העדכון."
                : message.getText();
        setStatus("העדכון נכשל – השינויים נשארו בטופס", StatusKind.ERROR);
        Dialogs.error("העדכון נכשל", reason);
    }

    private void handleServerError(Message message) {
        boolean wasBusy = saving || loading;
        if (saving) {
            pendingUpdateVendorId = -1;
            setSaving(false);
        }
        loading = false;
        stopTimeoutIfIdle();
        updatePlaceholder();
        String reason = message.getText() == null || message.getText().isBlank()
                ? "אירעה שגיאה בשרת."
                : message.getText();
        setStatus("שגיאה מהשרת: " + reason, StatusKind.ERROR);
        if (wasBusy) {
            Dialogs.error("שגיאה מהשרת", reason);
        }
    }

    private void onServerTimeout() {
        if (saving) {
            pendingUpdateVendorId = -1;
            setSaving(false);
            setStatus("השרת לא הגיב לבקשת העדכון", StatusKind.ERROR);
            Dialogs.error("אין תגובה מהשרת",
                    "השרת לא הגיב לבקשת העדכון תוך " + (int) SERVER_TIMEOUT.toSeconds() + " שניות.\n"
                            + "השינויים נשארו בטופס – ניתן לנסות לשלוח שוב.");
        }
        if (loading) {
            loading = false;
            updatePlaceholder();
            setStatus("השרת לא החזיר את רשימת הספקים – נסו לרענן (F5)", StatusKind.ERROR);
        }
    }

    // ------------------------------------------------------------------ list helpers

    private void requestVendors() {
        if (!connected) {
            updatePlaceholder();
            return;
        }
        try {
            client.requestAllVendors();
            loading = true;
            serverTimeout.playFromStart();
        } catch (IOException e) {
            loading = false;
            setStatus("לא ניתן לבקש את רשימת הספקים מהשרת", StatusKind.ERROR);
        }
        updatePlaceholder();
    }

    private void applyFilters() {
        String query = searchField.getText() == null ? "" : searchField.getText().strip().toLowerCase(Locale.ROOT);
        String queryDigits = query.replaceAll("\\D", "");
        ServiceType type = typeFilter.getValue() == null ? null : typeFilter.getValue().value();
        VendorStatus status = statusFilter.getValue() == null ? null : statusFilter.getValue().value();

        suppressSelectionEvents = true;
        try {
            filteredVendors.setPredicate(vendor ->
                    (type == null || vendor.getServiceTypes().contains(type))
                            && (status == null || vendor.getStatus() == status)
                            && matchesQuery(vendor, query, queryDigits));
        } finally {
            suppressSelectionEvents = false;
        }
        if (currentVendor != null) {
            selectInTable(currentVendor.getId());
        }
        updateCountLabel();
        updatePlaceholder();
    }

    private static boolean matchesQuery(Vendor vendor, String query, String queryDigits) {
        if (query.isEmpty()) {
            return true;
        }
        ContactDetails contact = vendor.getContact();
        if (containsIgnoreCase(vendor.getName(), query)
                || containsIgnoreCase(vendor.getCity(), query)
                || containsIgnoreCase(vendor.getServiceTypesDisplay(), query)
                || containsIgnoreCase(contact.getContactName(), query)
                || containsIgnoreCase(contact.getEmail(), query)
                || containsIgnoreCase(contact.getAddress(), query)
                || String.valueOf(vendor.getId()).equals(query)) {
            return true;
        }
        // "0501234567" also finds "050-1234567"
        return queryDigits.length() >= 3 && contact.getPhone().replaceAll("\\D", "").contains(queryDigits);
    }

    private static boolean containsIgnoreCase(String text, String lowerCaseQuery) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(lowerCaseQuery);
    }

    private Vendor findVendor(int id) {
        for (Vendor vendor : vendors) {
            if (vendor.getId() == id) {
                return vendor;
            }
        }
        return null;
    }

    private void replaceVendor(Vendor updated) {
        suppressSelectionEvents = true;
        try {
            for (int i = 0; i < vendors.size(); i++) {
                if (vendors.get(i).getId() == updated.getId()) {
                    vendors.set(i, updated);
                    break;
                }
            }
        } finally {
            suppressSelectionEvents = false;
        }
        if (currentVendor != null) {
            selectInTable(currentVendor.getId());
        }
    }

    /** Selects the row of the given vendor without triggering the selection logic. */
    private void selectInTable(int vendorId) {
        suppressSelectionEvents = true;
        try {
            List<Vendor> rows = vendorTable.getItems();
            for (int i = 0; i < rows.size(); i++) {
                if (rows.get(i).getId() == vendorId) {
                    if (vendorTable.getSelectionModel().getSelectedIndex() != i) {
                        vendorTable.getSelectionModel().clearAndSelect(i);
                    }
                    return;
                }
            }
            vendorTable.getSelectionModel().clearSelection();
        } finally {
            suppressSelectionEvents = false;
        }
    }

    private void highlightVendor(int vendorId) {
        highlightedVendorId = vendorId;
        vendorTable.refresh();
        highlightTimer.playFromStart();
    }

    private void updateCountLabel() {
        int shown = filteredVendors.size();
        int total = vendors.size();
        // Numbers are kept at the end of each phrase: JavaFX drops the space in "<Hebrew> 12 <Hebrew>".
        countLabel.setText(shown == total
                ? "סה״כ ספקים: " + total
                : "תוצאות: " + shown + "  ·  סה״כ ספקים: " + total);
    }

    private void updatePlaceholder() {
        if (!vendors.isEmpty()) {
            tablePlaceholder.setText("לא נמצאו ספקים התואמים לחיפוש");
        } else if (!connected) {
            tablePlaceholder.setText("אין חיבור לשרת");
        } else if (loading) {
            tablePlaceholder.setText("טוען את רשימת הספקים מהשרת...");
        } else {
            tablePlaceholder.setText("אין ספקים במאגר");
        }
    }

    // ------------------------------------------------------------------ selection + editor

    private void onSelectionChanged(Vendor selected) {
        if (suppressSelectionEvents || selected == null) {
            // null = the selected row was hidden by a filter; keep editing the same vendor.
            return;
        }
        if (currentVendor != null && selected.getId() == currentVendor.getId()) {
            return;
        }
        if (saving) {
            // Do not switch vendors while waiting for the server's answer.
            Platform.runLater(() -> selectInTable(currentVendor == null ? -1 : currentVendor.getId()));
            return;
        }
        if (isDirty()) {
            Vendor previous = currentVendor;
            // Open the dialog after the current selection event has finished.
            Platform.runLater(() -> confirmSwitchVendor(previous, selected));
            return;
        }
        showVendor(selected);
    }

    private void confirmSwitchVendor(Vendor previous, Vendor target) {
        boolean discard = Dialogs.confirm(
                "שינויים שלא נשלחו",
                "פרטי הקשר של \"" + previous.getName() + "\" שונו אך עדיין לא נשלחו לשרת.\n"
                        + "לעבור ל\"" + target.getName() + "\" בלי לשמור את השינויים?",
                "מעבר ללא שמירה",
                "המשך עריכה");
        if (discard) {
            Vendor fresh = findVendor(target.getId());
            showVendor(fresh != null ? fresh : target);
            selectInTable(target.getId());
        } else {
            selectInTable(previous.getId());
        }
    }

    /** Shows the vendor in the editor (or the "no vendor selected" message for {@code null}). */
    private void showVendor(Vendor vendor) {
        currentVendor = vendor;
        showAllErrors = false;
        boolean hasVendor = vendor != null;
        editorBox.setVisible(hasVendor);
        noSelectionBox.setVisible(!hasVendor);
        if (hasVendor) {
            showVendorInfo(vendor);
            populateForm(vendor.getContact());
        } else {
            populateForm(new ContactDetails("", "", "", ""));
        }
    }

    /** Read-only vendor information (header of the editor). */
    private void showVendorInfo(Vendor vendor) {
        vendorNameLabel.setText(vendor.getName());
        statusBadge.setText(vendor.getStatus().getDisplayName());
        statusBadge.getStyleClass().setAll("label", "badge", statusStyleClass(vendor.getStatus()));
        sponsoredBadge.setVisible(vendor.isSponsored());
        sponsoredBadge.setManaged(vendor.isSponsored());
        idValueLabel.setText(String.valueOf(vendor.getId()));
        typesValueLabel.setText(vendor.getServiceTypesDisplay());
        cityValueLabel.setText(vendor.getCity());
        ratingValueLabel.setText(vendor.getRating() > 0
                ? String.format(Locale.ROOT, "★ %.1f", vendor.getRating())
                : "אין דירוג עדיין");
    }

    private void populateForm(ContactDetails contact) {
        populatingForm = true;
        try {
            contactNameField.setText(contact.getContactName());
            phoneField.setText(contact.getPhone());
            emailField.setText(contact.getEmail());
            addressField.setText(contact.getAddress());
        } finally {
            populatingForm = false;
        }
        updateFormState();
    }

    /** The form's values in the canonical form that is sent to the server. */
    private ContactDetails readForm() {
        return ContactValidator.normalize(new ContactDetails(
                contactNameField.getText(), phoneField.getText(), emailField.getText(), addressField.getText()));
    }

    private boolean isDirty() {
        return currentVendor != null
                && !readForm().equals(ContactValidator.normalize(currentVendor.getContact()));
    }

    /** Refreshes error messages, the "unsaved changes" marker and which buttons are enabled. */
    private void updateFormState() {
        if (currentVendor == null) {
            fieldErrors.values().forEach(label -> showFieldError(label, null));
            fieldInputs.values().forEach(input -> input.getStyleClass().remove(FIELD_INVALID));
            dirtyLabel.setVisible(false);
            dirtyLabel.setManaged(false);
            saveButton.setDisable(true);
            revertButton.setDisable(true);
            return;
        }
        ContactDetails form = readForm();
        ContactDetails original = ContactValidator.normalize(currentVendor.getContact());
        Map<ContactField, String> errors = ContactValidator.validate(form);
        for (ContactField field : ContactField.values()) {
            boolean changed = !fieldValue(form, field).equals(fieldValue(original, field));
            String error = errors.get(field);
            boolean show = error != null && (showAllErrors || changed);
            showFieldError(fieldErrors.get(field), show ? error : null);
            TextField input = fieldInputs.get(field);
            input.getStyleClass().remove(FIELD_INVALID);
            if (show) {
                input.getStyleClass().add(FIELD_INVALID);
            }
            input.setEditable(!saving);
        }
        boolean dirty = !form.equals(original);
        dirtyLabel.setVisible(dirty);
        dirtyLabel.setManaged(dirty);
        saveButton.setDisable(!dirty || !errors.isEmpty() || saving || !connected);
        revertButton.setDisable(!dirty || saving);
    }

    private static String fieldValue(ContactDetails details, ContactField field) {
        return switch (field) {
            case CONTACT_NAME -> details.getContactName();
            case PHONE -> details.getPhone();
            case EMAIL -> details.getEmail();
            case ADDRESS -> details.getAddress();
        };
    }

    private static void showFieldError(Label label, String error) {
        boolean show = error != null;
        label.setText(show ? error : "");
        label.setVisible(show);
        label.setManaged(show);
    }

    private void focusFirstInvalidField(Map<ContactField, String> errors) {
        for (ContactField field : ContactField.values()) {
            if (errors.containsKey(field)) {
                fieldInputs.get(field).requestFocus();
                return;
            }
        }
    }

    // ------------------------------------------------------------------ screen state

    private void setSaving(boolean value) {
        saving = value;
        savingBox.setVisible(value);
        savingBox.setManaged(value);
        refreshButton.setDisable(value || !connected);
        updateFormState();
    }

    private void setConnected(boolean value) {
        connected = value;
        connectionLabel.setText(value
                ? "מחובר לשרת " + client.getHost() + ":" + client.getPort()
                : "מנותק מהשרת");
        connectionDot.getStyleClass().remove("offline");
        if (!value) {
            connectionDot.getStyleClass().add("offline");
        }
        reconnectButton.setVisible(!value);
        reconnectButton.setManaged(!value);
        refreshButton.setDisable(!value || saving);
        updateFormState();
    }

    private void setStatus(String text, StatusKind kind) {
        statusLabel.setText(text);
        statusLabel.getStyleClass().removeAll("status-info", "status-success", "status-error");
        statusLabel.getStyleClass().add(switch (kind) {
            case INFO -> "status-info";
            case SUCCESS -> "status-success";
            case ERROR -> "status-error";
        });
    }

    private void stopTimeoutIfIdle() {
        if (!saving && !loading) {
            serverTimeout.stop();
        }
    }

    private static String statusStyleClass(VendorStatus status) {
        return switch (status) {
            case APPROVED -> "badge-approved";
            case PENDING_APPROVAL -> "badge-pending";
            case BLOCKED, REJECTED -> "badge-blocked";
        };
    }

    // ------------------------------------------------------------------ window life-cycle

    /** Called when the user closes the window. @return {@code true} if the window may close */
    boolean confirmExit() {
        if (saving) {
            return Dialogs.confirm("עדכון בתהליך",
                    "העדכון עדיין נשלח לשרת. לצאת בכל זאת?",
                    "יציאה", "המתנה");
        }
        if (isDirty()) {
            return Dialogs.confirm("שינויים שלא נשלחו",
                    "יש שינויים בפרטי הקשר שעדיין לא נשלחו לשרת. לצאת בלי לשמור אותם?",
                    "יציאה ללא שמירה", "חזרה לעריכה");
        }
        return true;
    }

    /** Stops listening to the server when the screen is closed. */
    void dispose() {
        client.removeListener(this);
        serverTimeout.stop();
        highlightTimer.stop();
    }
}
