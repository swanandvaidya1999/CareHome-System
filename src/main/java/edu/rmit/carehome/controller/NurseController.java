package edu.rmit.carehome.controller;

import edu.rmit.carehome.MainApp;
import edu.rmit.carehome.model.*;
import edu.rmit.carehome.service.CareHomeService;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import edu.rmit.carehome.exception.ValidationException;
import javafx.scene.layout.GridPane;
import javafx.scene.shape.Rectangle;
import javafx.scene.paint.Color;
import javafx.scene.control.Tooltip;
import javafx.geometry.Insets;
import javafx.scene.layout.StackPane;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Controller for the Nurse Dashboard in the CareHome Management System.
 * Handles all nurse-related workflows including:
 *  - Administering prescribed medicines with automatic logging and timestamp tracking
 *  - Managing resident movements between rooms and beds (with gender validation)
 *  - Viewing and refreshing live resident and ward data
 *  - Displaying an interactive color-coded ward map showing bed occupancy (red = female, blue = male, white = vacant)
 *  - Persisting updates to the SQLite database with confirmation popups
 *  - Providing real-time visual feedback through status labels and alerts
 * Integrates directly with CareHomeService for backend data operations,
 * ensuring synchronized updates across prescriptions, residents, and room allocations.
 * Uses JavaFX components (ComboBoxes, Tables, GridPanes, and Alerts) for
 * interactive UI handling and seamless user experience.
 */

public class NurseController {

    //  Resident Display
    @FXML
    private ListView<String> residentList;

    //  Administer Medicine
    @FXML
    private ComboBox<Resident> residentComboBox;
    @FXML
    private ComboBox<String> medicineComboBox;
    @FXML
    private TextField doseField;

    //  Move Resident
    @FXML
    private ComboBox<Room> fromRoomCombo;
    @FXML
    private ComboBox<Bed> fromBedCombo;
    @FXML
    private ComboBox<Room> toRoomCombo;
    @FXML
    private ComboBox<Bed> toBedCombo;
    @FXML
    private VBox wardContainer; // 🔹 Ward structure area

    //  Status & Actions
    @FXML
    private Label statusLabel;
    @FXML
    private Button moveButton;
    @FXML
    private Button administerButton;

    private final CareHomeService service = CareHomeService.getInstance();
    private Nurse loggedNurse;

    //  INITIALIZATION

    public void setNurse(Nurse nurse) {
        this.loggedNurse = nurse;
        statusLabel.setText("Logged in as: " + nurse.getName() + " (" + nurse.getId() + ")");
        refreshResidentList();
        populateResidentDropdown();
        initializeRoomCombos();
        loadWardMap(); // 🔹 Show ward map immediately
    }


    //  RESIDENT LIST

    private void refreshResidentList() {
        residentList.getItems().clear();
        List<Room> rooms = new ArrayList<>(service.getAllRooms());

        for (Room room : rooms) {
            for (Bed bed : room.getBeds()) {
                if (!bed.isVacant()) {
                    Resident r = bed.peekResident();
                    residentList.getItems().add(String.format(
                            "%s (ID=%s) - Room %d Bed %d [%s]",
                            r.getName(), r.getId(), room.getNumber(), bed.getNumber(), r.getGender()
                    ));
                }
            }
        }

        if (residentList.getItems().isEmpty()) {
            residentList.getItems().add("No residents currently admitted.");
        }
    }

    @FXML
    private void handleRefreshResidents() {
        refreshResidentList();
        loadWardMap(); // refresh map as well
    }

    //  MEDICINE ADMINISTRATION

    private void populateResidentDropdown() {
        List<Resident> residents = new ArrayList<>(service.getAllResidents());
        residentComboBox.setItems(FXCollections.observableArrayList(residents));

        residentComboBox.setOnAction(e -> {
            Resident selected = residentComboBox.getValue();
            if (selected != null) populateMedicineDropdown(selected);
        });
    }

    private void showPopup(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    private void populateMedicineDropdown(Resident resident) {
        medicineComboBox.getItems().clear();

        List<Prescription> all = service.getAllPrescriptions();
        List<String> meds = all.stream()
                .filter(p -> p.getResidentId().equals(resident.getId()))
                .flatMap(p -> p.getSchedule().keySet().stream())
                .distinct()
                .collect(Collectors.toList());

        if (meds.isEmpty()) {
            medicineComboBox.getItems().add("No prescriptions");
            medicineComboBox.setDisable(true);
        } else {
            medicineComboBox.setItems(FXCollections.observableArrayList(meds));
            medicineComboBox.setDisable(false);
        }
    }

    @FXML
    private void handleAdministerMedicine() {
        try {
            Resident r = residentComboBox.getValue();
            String med = medicineComboBox.getValue();
            String dose = doseField.getText().trim();

            if (r == null || med == null || dose.isEmpty()) {
                showPopup(Alert.AlertType.WARNING, "Missing Selection", "Please select both source and destination room/bed.");
                return;
            }

            // verify prescription exists
            boolean hasPrescription = service.getAllPrescriptions().stream()
                    .anyMatch(p -> p.getResidentId().equals(r.getId()) && p.getSchedule().containsKey(med));

            if (!hasPrescription) {
                showPopup(Alert.AlertType.ERROR, "Prescription Not Found",
                        "No prescription found for " + r.getName() + " with medicine '" + med + "'.");
                return;
            }

            LocalDateTime now = LocalDateTime.now();
            service.administerMedicineAt(loggedNurse, r.getId(), med, dose, now);

            statusLabel.setText(String.format(
                    " Recorded: %s (%s) given to %s at %s",
                    med, dose, r.getName(), now.toLocalTime().withNano(0)
            ));
            statusLabel.setStyle("-fx-text-fill: green;");

            doseField.clear();
            medicineComboBox.getSelectionModel().clearSelection();
            residentComboBox.getSelectionModel().clearSelection();

        } catch (Exception e) {
            showPopup(Alert.AlertType.ERROR, "Error", "An error occurred: " + e.getMessage());

        }
    }


    //  MOVE RESIDENT

    private void initializeRoomCombos() {
        List<Room> rooms = new ArrayList<>(service.getAllRooms());
        fromRoomCombo.setItems(FXCollections.observableArrayList(rooms));
        toRoomCombo.setItems(FXCollections.observableArrayList(rooms));

        fromRoomCombo.setOnAction(this::updateFromBedCombo);
        toRoomCombo.setOnAction(this::updateToBedCombo);
    }

    private void updateFromBedCombo(ActionEvent event) {
        Room selected = fromRoomCombo.getValue();
        if (selected != null) {
            List<Bed> occupiedBeds = selected.getBeds().stream()
                    .filter(b -> !b.isVacant())
                    .collect(Collectors.toList());
            fromBedCombo.setItems(FXCollections.observableArrayList(occupiedBeds));
        } else {
            fromBedCombo.getItems().clear();
        }
    }

    private void updateToBedCombo(ActionEvent event) {
        Room selected = toRoomCombo.getValue();
        if (selected != null) {
            List<Bed> vacantBeds = selected.getBeds().stream()
                    .filter(Bed::isVacant)
                    .collect(Collectors.toList());
            toBedCombo.setItems(FXCollections.observableArrayList(vacantBeds));
        } else {
            toBedCombo.getItems().clear();
        }
    }

    @FXML
    private void handleMoveResident() {
        try {
            Room fromRoom = fromRoomCombo.getValue();
            Room toRoom = toRoomCombo.getValue();
            Bed fromBed = fromBedCombo.getValue();
            Bed toBed = toBedCombo.getValue();

            if (fromRoom == null || toRoom == null || fromBed == null || toBed == null) {
                showPopup(Alert.AlertType.WARNING, "Missing Selection", "Please select both source and destination room/bed.");
                return;
            }

            if (fromBed.isVacant()) {
                showPopup(Alert.AlertType.WARNING, "Invalid Source", "Source bed is vacant.");
                return;
            }

            if (!toBed.isVacant()) {
                showPopup(Alert.AlertType.WARNING, "Invalid Destination", "Destination bed is already occupied.");
                return;
            }

            Resident moving = fromBed.peekResident();

            boolean hasOppositeGender = toRoom.getBeds().stream()
                    .filter(b -> !b.isVacant())
                    .map(b -> b.peekResident().getGender())
                    .anyMatch(g -> g != moving.getGender());

            if (hasOppositeGender) {
                showPopup(Alert.AlertType.WARNING, "Gender Restriction", "Cannot move: destination room has opposite gender resident.");
                return;
            }

            service.moveResident(loggedNurse, fromBed, toBed);
            refreshResidentList();
            loadWardMap();

            statusLabel.setText(" Resident " + moving.getName() + " moved successfully.");
            statusLabel.setStyle("-fx-text-fill: green;");

            fromRoomCombo.getSelectionModel().clearSelection();
            fromBedCombo.getItems().clear();
            toRoomCombo.getSelectionModel().clearSelection();
            toBedCombo.getItems().clear();

        } catch (Exception e) {
            showPopup(Alert.AlertType.ERROR, "Move Failed", "Error moving resident: " + e.getMessage());
        }
    }


    //  WARD MAP

    private void loadWardMap() {
        if (wardContainer == null) return;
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

    // Reused from ManagerController
    private VBox createRoomBox(Room room) {
        GridPane bedGrid = new GridPane();
        bedGrid.setHgap(5);
        bedGrid.setVgap(5);

        int index = 0;
        for (Bed bed : room.getBeds()) {
            int bedNumber = ++index;

            Rectangle bedRect = new Rectangle(25, 25);
            bedRect.setArcWidth(5);
            bedRect.setArcHeight(5);
            bedRect.setStroke(Color.GRAY);
            bedRect.setStrokeWidth(1);

            String color = "white";
            String tooltipText = "Bed " + bedNumber + " – Available";

            try {
                Resident resident = bed.getResident();
                if (resident != null) {
                    Gender gender = resident.getGender();
                    color = (gender == Gender.MALE) ? "blue" : "red";
                    tooltipText = "Bed " + bedNumber + " – " + resident.getName() + " (" + gender + ")";
                }
            } catch (Exception ignored) {}

            bedRect.setFill(Color.web(color));

            Label bedLabel = new Label(String.valueOf(bedNumber));
            bedLabel.setStyle("-fx-font-size:10px; -fx-font-weight:bold; -fx-text-fill:black;");

            StackPane bedPane = new StackPane(bedRect, bedLabel);
            bedPane.setPrefSize(25, 25);

            Tooltip tooltip = new Tooltip(tooltipText);
            Tooltip.install(bedPane, tooltip);

            int col = (bedNumber - 1) % 2;
            int row = (bedNumber - 1) / 2;
            bedGrid.add(bedPane, col, row);
        }

        Label roomLabel = new Label("Room " + room.getNumber());
        roomLabel.setStyle("-fx-font-weight:bold;");

        VBox roomBox = new VBox(5, roomLabel, bedGrid);
        roomBox.setPadding(new Insets(8));
        roomBox.setStyle("-fx-border-color: lightgray; -fx-border-width: 1; -fx-background-color: white;");

        return roomBox;
    }

    //  SAVE TO DATABASE


    @FXML
    private void handleSaveToDatabase() {
        try {
            service.saveToDatabase();

            //  Confirmation popup (same style as Doctor/Manager)
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Database Save");
            alert.setHeaderText(null);
            alert.setContentText(" Data saved successfully to carehome.db");
            alert.showAndWait();

            //  Status label update
            statusLabel.setText(" Data saved successfully to carehome.db");
            statusLabel.setStyle("-fx-text-fill: green;");

            //  Refresh visible lists and ward map
            handleRefreshResidents();
            loadWardMap();

        } catch (Exception e) {
            e.printStackTrace();

            //  Error popup
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Save Failed");
            alert.setHeaderText("Database Save Error");
            alert.setContentText(" " + e.getMessage());
            alert.showAndWait();

            //  Status label feedback
            statusLabel.setText(" Error saving to database: " + e.getMessage());
            statusLabel.setStyle("-fx-text-fill: red;");
        }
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
            statusLabel.setText(" Failed to logout: " + e.getMessage());
            statusLabel.setStyle("-fx-text-fill: red;");
        }
    }
}
