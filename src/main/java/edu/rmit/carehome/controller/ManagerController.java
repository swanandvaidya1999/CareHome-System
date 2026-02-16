package edu.rmit.carehome.controller;

import edu.rmit.carehome.MainApp;
import edu.rmit.carehome.model.*;
import edu.rmit.carehome.service.CareHomeService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.scene.layout.VBox;
import javafx.scene.layout.GridPane;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import edu.rmit.carehome.exception.BedVacantException;
import javafx.scene.shape.Rectangle;
import javafx.scene.paint.Color;
import javafx.scene.control.Tooltip;
import javafx.geometry.Insets;
import javafx.scene.layout.StackPane;

import java.time.*;
import java.util.*;

/**
 * Controller for the Manager Dashboard in the CareHome Management System.
 * Oversees all administrative operations, including:
 *  - Staff management (add, update passwords, assign shifts)
 *  - Shift roster creation, viewing, and compliance validation
 *  - Resident admission with gender validation and room/bed allocation
 *  - Ward and room visualization with interactive color-coded bed occupancy
 *  - Compliance summary and action log review
 *  - Database persistence (save/load using SQLite)
 * Acts as the main coordination hub for the managerial UI.
 * Integrates tightly with the CareHomeService layer for data operations.
 * Uses JavaFX components (tables, forms, grids, dialogs) for dynamic interaction.
 * Provides real-time visual feedback, error handling, and confirmation dialogs.
 */

public class ManagerController {

    //  STAFF MANAGEMENT
    @FXML private TextField staffNameField;
    @FXML private TextField staffRoleField;
    @FXML private PasswordField staffPasswordField;
    @FXML private Label staffMsgLabel;
    @FXML private TableView<Staff> staffTable;
    @FXML private TableColumn<Staff, String> colId;
    @FXML private TableColumn<Staff, String> colName;
    @FXML private TableColumn<Staff, String> colRole;
    @FXML private TabPane tabPane;


    // ROOM & RESIDENT VIEWS
    @FXML private TextArea roomArea;
    @FXML private TextArea residentArea;

    //  COMPLIANCE & LOGS
    @FXML private TextArea logArea;
    @FXML private Label complianceLabel;
    @FXML private TextArea complianceArea;

    //  SHIFT MANAGEMENT
    @FXML private ComboBox<Staff> staffShiftBox;
    @FXML private DatePicker shiftDatePicker;
    @FXML private ComboBox<String> startTimeBox;
    @FXML private ComboBox<String> endTimeBox;
    @FXML private Label shiftMsgLabel;

    // Roster table
    @FXML private TableView<ShiftDisplay> rosterTable;
    @FXML private TableColumn<ShiftDisplay, String> colStaffName;
    @FXML private TableColumn<ShiftDisplay, String> colStaffRole;
    @FXML private TableColumn<ShiftDisplay, String> colShiftDate;
    @FXML private TableColumn<ShiftDisplay, String> colShiftStart;
    @FXML private TableColumn<ShiftDisplay, String> colShiftEnd;
    @FXML private TableColumn<ShiftDisplay, String> colShiftHours;

    private final CareHomeService service = CareHomeService.getInstance();
    private Manager currentManager;


    //  INITIALIZATION

    @FXML
    private void initialize() {
        // Detect current manager
        currentManager = (Manager) service.getStaffByName("Manager Mary");
        if (currentManager == null)
            currentManager = (Manager) service.getStaff("M1");

        // Setup staff table
        colId.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getId()));
        colName.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getName()));
        colRole.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getRole().name()));
        refreshStaffTable();

        // Setup shift management controls
        if (staffShiftBox != null)
            staffShiftBox.setItems(FXCollections.observableArrayList(service.getAllStaff()));
        if (shiftDatePicker != null)
            shiftDatePicker.setValue(LocalDate.now());
        if (startTimeBox != null && endTimeBox != null) {
            ObservableList<String> times = FXCollections.observableArrayList();
            for (int h = 0; h < 24; h++) {
                for (int m = 0; m < 60; m += 30) {
                    times.add(String.format("%02d:%02d", h, m));
                }
            }
            startTimeBox.setItems(times);
            endTimeBox.setItems(times);
        }

        // Setup roster table columns
        if (rosterTable != null) {
            colStaffName.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getStaffName()));
            colStaffRole.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getStaffRole()));
            colShiftDate.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getDate()));
            colShiftStart.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getStart()));
            colShiftEnd.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getEnd()));
            colShiftHours.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getHours()));
        }
        populateRoomOverview();
        handleRefreshResidents();
    }

    //  STAFF MANAGEMENT
    @FXML
    private void handleAddStaff() {
        try {
            String name = staffNameField.getText().trim();
            String roleStr = staffRoleField.getText().trim().toLowerCase();
            String password = staffPasswordField.getText().trim();

            if (name.isEmpty() || password.isEmpty() || roleStr.isEmpty()) {
                setLabelError(staffMsgLabel, "All fields are required.");
                return;
            }

            Role role;
            switch (roleStr) {
                case "doctor" -> role = Role.DOCTOR;
                case "nurse" -> role = Role.NURSE;
                case "manager" -> role = Role.MANAGER;
                default -> throw new IllegalArgumentException("Invalid role: " + roleStr);
            }

            Staff newStaff = service.addStaff(name, password, role, currentManager.getId());
            setLabelSuccess(staffMsgLabel, "Added " + newStaff.getRole() + " successfully.");

            staffNameField.clear();
            staffRoleField.clear();
            staffPasswordField.clear();
            refreshStaffTable();

            if (staffShiftBox != null)
                staffShiftBox.setItems(FXCollections.observableArrayList(service.getAllStaff()));

        } catch (Exception e) {
            setLabelError(staffMsgLabel, "Error: " + e.getMessage());
        }
    }

    @FXML
    private void handleUpdatePassword() {
        try {
            Staff selected = staffTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                setLabelError(staffMsgLabel, "Select a staff member first.");
                return;
            }

            TextInputDialog dialog = new TextInputDialog();
            dialog.setHeaderText("Enter new password for " + selected.getName());
            dialog.setTitle("Update Password");
            dialog.setContentText("New password:");
            dialog.showAndWait().ifPresent(newPass -> {
                try {
                    service.updateStaffPassword(selected.getId(), newPass, currentManager.getId());
                    setLabelSuccess(staffMsgLabel, "Password updated for " + selected.getName());
                } catch (Exception ex) {
                    setLabelError(staffMsgLabel, "Error: " + ex.getMessage());
                }
            });

        } catch (Exception e) {
            setLabelError(staffMsgLabel, "Error: " + e.getMessage());
        }
    }

    //  SHIFT MANAGEMENT
    @FXML
    private void handleAssignShift() {
        try {
            Staff selected = staffShiftBox.getSelectionModel().getSelectedItem();
            if (selected == null) {
                setLabelError(shiftMsgLabel, "Please select a staff member.");
                return;
            }

            LocalDate date = shiftDatePicker.getValue();
            if (date == null) {
                setLabelError(shiftMsgLabel, "Please choose a date.");
                return;
            }

            String startStr = startTimeBox.getSelectionModel().getSelectedItem();
            String endStr = endTimeBox.getSelectionModel().getSelectedItem();
            if (startStr.isEmpty() || endStr.isEmpty()) {
                setLabelError(shiftMsgLabel, "Start and end times required.");
                return;
            }

            LocalTime start = LocalTime.parse(startStr);
            LocalTime end = LocalTime.parse(endStr);
            DayOfWeek day = date.getDayOfWeek();

            Shift shift = new Shift(date, start, end);
            service.assignShift(currentManager, selected.getId(), shift);

            setLabelSuccess(shiftMsgLabel, "Shift assigned for " + selected.getName() + " on " + date);

            // Reset inputs
            startTimeBox.getSelectionModel().clearSelection();
            endTimeBox.getSelectionModel().clearSelection();
            shiftDatePicker.setValue(LocalDate.now());

            // Refresh roster table so the new shift appears right away
            handleViewRoster();

        } catch (Exception e) {
            setLabelError(shiftMsgLabel, "Error: " + e.getMessage());
        }
    }

    @FXML
    private void handleViewRoster() {
        try {
            Map<Staff, List<Shift>> roster = service.getAllShiftsByStaff();
            ObservableList<ShiftDisplay> data = FXCollections.observableArrayList();

            // Build display rows
            roster.entrySet().stream()
                    .sorted(Comparator.comparing(e -> e.getKey().getName()))
                    .forEach(entry -> entry.getValue().stream()
                            .sorted(Comparator.comparing(Shift::getDate).thenComparing(Shift::getStart))
                            .forEach(sh -> data.add(new ShiftDisplay(
                                    entry.getKey().getName(),
                                    entry.getKey().getRole().name(),
                                    sh.getDate().toString() + " (" + sh.getDate().getDayOfWeek() + ")",
                                    sh.getStart().toString(),
                                    sh.getEnd().toString(),
                                    String.format("%.1f", sh.getHours())
                            ))));

            rosterTable.setItems(data);
            handleViewUnallocatedStaff();

        } catch (Exception e) {
            showError("Error", e.getMessage());
        }
    }
    @FXML private TextArea unallocatedArea;

    @FXML
    private void handleViewUnallocatedStaff() {
        StringBuilder sb = new StringBuilder();
        for (Staff s : service.getAllStaff()) {
            if (s.getRole() == Role.DOCTOR || s.getRole() == Role.NURSE) {
                List<Shift> shifts = service.getShiftsForStaff(s.getId());
                if (shifts == null || shifts.isEmpty()) {
                    sb.append(s.getName())
                            .append(" (").append(s.getRole()).append(")")
                            .append(" — No shifts assigned\n");
                }
            }
        }

        if (sb.isEmpty()) {
            unallocatedArea.setText(" All doctors and nurses are rostered.");
        } else {
            unallocatedArea.setText(sb.toString());
        }
    }

    //  ROOMS & RESIDENTS

    @FXML private VBox wardContainer;

    @FXML
    private void handleRefreshRooms() {
        wardContainer.getChildren().clear();

        for (Ward ward : service.getAllWards()) {
            VBox wardBox = new VBox(10);
            Label wardLabel = new Label("Ward " + ward.getName());
            wardLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
            wardBox.getChildren().add(wardLabel);

            GridPane grid = new GridPane();
            grid.setHgap(10);
            grid.setVgap(10);

            int row = 0, col = 0;
            for (Room room : ward.getRooms()) {
                GridPane roomPane = new GridPane();
                roomPane.setHgap(5);
                roomPane.setVgap(5);
                roomPane.setStyle("-fx-border-color: black; -fx-padding: 5;");

                for (int i = 0; i < room.getBeds().size(); i++) {
                    Bed bed = room.getBeds().get(i);
                    Label bedBox = new Label("  ");
                    bedBox.setPrefSize(20, 20);
                    bedBox.setStyle(bed.isVacant()
                            ? "-fx-background-color: blue;"
                            : "-fx-background-color: red;");
                    roomPane.add(bedBox, i % 2, i / 2);
                }

                grid.add(roomPane, col, row);
                col++;
                if (col >= 2) { col = 0; row++; }
            }

            wardBox.getChildren().add(grid);
            wardContainer.getChildren().add(wardBox);
        }
    }


    @FXML
    private void handleRefreshResidents() {
        StringBuilder sb = new StringBuilder();
        for (Room room : service.getAllRooms()) {
            for (Bed bed : room.getBeds()) {
                if (!bed.isVacant()) {
                    Resident r = bed.peekResident();
                    sb.append("Resident: ").append(r.getName())
                            .append(" | ID: ").append(r.getId())
                            .append(" | Gender: ").append(r.getGender())
                            .append(" | Room: ").append(room.getNumber())
                            .append(" | Bed: ").append(bed.getNumber())
                            .append("\n");
                }
            }
        }
        residentArea.setText(sb.toString());
    }

    @FXML
    private void handleAddResident() {
        try {
            // Load the FXML dialog
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/add_resident_form.fxml"));
            DialogPane pane = loader.load();
            AddResidentController controller = loader.getController();

            // Create and configure dialog
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Add Resident");
            dialog.initOwner(tabPane.getScene().getWindow());
            dialog.setDialogPane(pane);

            // Show the dialog and wait for result
            Optional<ButtonType> result = dialog.showAndWait();
            if (result.isPresent() && result.get().getButtonData() == ButtonBar.ButtonData.OK_DONE) {

                // Collect data from form
                AddResidentController.ResidentFormData data = controller.getFormData();

                // Validate room existence
                Room room = service.getRoomByNumber(data.room);
                if (room == null) {
                    throw new IllegalArgumentException("Invalid room number: " + data.room);
                }

                // Validate gender consistency within the room
                for (Bed bed : room.getBeds()) {
                    if (!bed.isVacant()) {
                        Resident existing = bed.peekResident();
                        if (existing.getGender() != data.gender) {
                            throw new IllegalArgumentException(
                                    "Cannot add " + data.gender + " to Room " + data.room +
                                            " — already occupied by " + existing.getGender() + "."
                            );
                        }
                    }
                }

                // Add resident using the CareHomeService
                Resident newResident = service.addResident(
                        data.name, data.gender, data.age, data.room, data.bed, currentManager.getId()
                );

                // Show success feedback
                showInfo(
                        "Resident Added",
                        newResident.getName() + " added successfully to Room " +
                                data.room + ", Bed " + data.bed
                );

                handleRefreshResidents();
                populateRoomOverview();

            }

        } catch (IllegalArgumentException ex) {
            showError("Add Resident Failed", ex.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            showError("Add Resident Failed", "Unexpected error: " + e.getMessage());
        }
    }


    private void populateRoomOverview() {
        wardContainer.getChildren().clear();

        for (Ward ward : service.getAllWards()) {
            Label wardLabel = new Label("Ward " + ward.getName());
            wardLabel.setStyle("-fx-font-size:16px; -fx-font-weight:bold;");

            GridPane grid = new GridPane();
            grid.setHgap(15);
            grid.setVgap(15);

            int row = 0, col = 0;
            for (Room room : ward.getRooms()) {
                VBox roomBox = createRoomBox(room);
                grid.add(roomBox, col, row);

                col++;
                if (col == 2) { col = 0; row++; }
            }

            VBox wardBox = new VBox(10, wardLabel, grid);
            wardBox.setStyle("-fx-border-color:gray; -fx-padding:10;");
            wardContainer.getChildren().add(wardBox);
        }
    }

    private VBox createRoomBox(Room room) {
        // Create grid for bed visualization
        GridPane bedGrid = new GridPane();
        bedGrid.setHgap(5);
        bedGrid.setVgap(5);

        int index = 0;
        for (Bed bed : room.getBeds()) {
            int bedNumber = ++index;

            // Create a small square to represent the bed
            Rectangle bedRect = new Rectangle(25, 25);
            bedRect.setArcWidth(5);
            bedRect.setArcHeight(5);
            bedRect.setStroke(Color.GRAY);
            bedRect.setStrokeWidth(1);

            // Determine bed color
            String color = "white"; // vacant = white
            String tooltipText = "Bed " + bedNumber + " – Available";
            try {
                Resident resident = bed.getResident();
                if (resident != null) {
                    Gender gender = resident.getGender();
                    color = (gender == Gender.MALE) ? "blue" : "red";
                    tooltipText = "Bed " + bedNumber + " – Occupied by "
                            + resident.getName() + " (" + gender + ")";
                }
            } catch (BedVacantException e) {
                // Bed is empty → keep default white
            }

            bedRect.setFill(Color.web(color));

            // Add bed number label
            Label bedLabel = new Label(String.valueOf(bedNumber));
            bedLabel.setStyle("-fx-font-size:10px; -fx-font-weight:bold; -fx-text-fill:black;");

            // Stack rectangle and label
            StackPane bedPane = new StackPane(bedRect, bedLabel);
            bedPane.setPrefSize(25, 25);

            // Tooltip
            Tooltip tooltip = new Tooltip(tooltipText);
            tooltip.setStyle("-fx-font-size:12px; -fx-font-family:'Segoe UI';");
            Tooltip.install(bedPane, tooltip);

            // Add to grid
            int col = (bedNumber - 1) % 2;
            int row = (bedNumber - 1) / 2;
            bedGrid.add(bedPane, col, row);
        }

        // Label + wrapper for the room
        Label roomLabel = new Label("Room " + room.getNumber());
        roomLabel.setStyle("-fx-font-weight:bold;");

        VBox roomBox = new VBox(5, roomLabel, bedGrid);
        roomBox.setPadding(new Insets(8));
        roomBox.setStyle("-fx-border-color: lightgray; -fx-border-width: 1; -fx-background-color: white;");

        return roomBox;
    }




    //  COMPLIANCE & LOGS
    @FXML
    private void handleCheckCompliance() {
        try {
            String summary = service.complianceSummary();

            if (summary.startsWith(" ")) {
                complianceLabel.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
                complianceLabel.setText("All shifts compliant ");
            } else {
                complianceLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
                complianceLabel.setText("Compliance issues found ");
            }

            complianceArea.setText(summary);

        } catch (Exception e) {
            complianceLabel.setStyle("-fx-text-fill: red;");
            complianceLabel.setText("Error checking compliance");
            complianceArea.setText(e.getMessage());
        }
    }


    @FXML
    private void handleViewLogs() {
        StringBuilder sb = new StringBuilder();
        for (ActionLog log : service.getLogs()) {
            sb.append(log).append("\n");
        }
        logArea.setText(sb.toString());
    }

    //  LOGOUT
    @FXML
    private void handleLogout() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/login.fxml"));
            Scene scene = new Scene(loader.load());
            Stage stage = MainApp.getPrimaryStage();
            stage.setScene(scene);
            stage.setTitle("CareHome System - Login");
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    //  UTILITIES
    private void refreshStaffTable() {
        ObservableList<Staff> data = FXCollections.observableArrayList(service.getAllStaff());
        staffTable.setItems(data);
    }

    private void setLabelError(Label label, String msg) {
        label.setText(msg);
        label.setStyle("-fx-text-fill: red;");
    }

    private void setLabelSuccess(Label label, String msg) {
        label.setText(msg);
        label.setStyle("-fx-text-fill: green;");
    }

    private void showInfo(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    private void showError(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
    public void setManager(Manager manager) {
        this.currentManager = manager;
        System.out.println("Logged in as Manager: " + manager.getName());
    }

    //  Row model for roster table
    public static class ShiftDisplay {
        private final String staffName;
        private final String staffRole;
        private final String date;
        private final String start;
        private final String end;
        private final String hours;

        public ShiftDisplay(String staffName, String staffRole, String date, String start, String end, String hours) {
            this.staffName = staffName;
            this.staffRole = staffRole;
            this.date = date;
            this.start = start;
            this.end = end;
            this.hours = hours;
        }

        public String getStaffName() { return staffName; }
        public String getStaffRole() { return staffRole; }
        public String getDate() { return date; }
        public String getStart() { return start; }
        public String getEnd() { return end; }
        public String getHours() { return hours; }
    }
//  DATABASE SAVE / LOAD
    @FXML
    private void handleSaveToDatabase() {
        try {
            service.saveToDatabase(); // uses JDBC SQLite backend
            showInfo("Database Save", " Data saved successfully to carehome.db");
        } catch (Exception e) {
            e.printStackTrace();
            showError("Save Failed", "Error saving data: " + e.getMessage());
        }
    }

    @FXML
    private void handleLoadFromDatabase() {
        try {
            service.loadFromDatabase();
            showInfo("Database Load", " Data loaded successfully from carehome.db");

            // Refresh all dashboard views
            refreshStaffTable();
            handleRefreshResidents();
            handleRefreshRooms();
            handleViewRoster();
            handleViewLogs();
            handleViewUnallocatedStaff();

        } catch (Exception e) {
            e.printStackTrace();
            showError("Load Failed", "Error loading data: " + e.getMessage());
        }
    }

}
