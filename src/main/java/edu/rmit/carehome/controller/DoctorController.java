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
import javafx.scene.layout.GridPane;
import java.time.LocalDateTime;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Controller for the Doctor Dashboard in the CareHome System.
 * Manages all doctor-side operations including:
 *  - Viewing and managing residents under care
 *  - Adding, editing, and removing prescriptions
 *  - Displaying all prescriptions across residents
 *  - Discharging patients directly from the UI
 *  - Saving prescription data to the SQLite database
 * Integrates tightly with CareHomeService for backend logic and data persistence.
 * Handles JavaFX UI elements such as tables, lists, and dialogs for real-time updates.
 * Ensures proper validation, confirmation, and user feedback through alerts.
 * Acts as the main bridge between the doctor interface and the service layer.
 */

public class DoctorController {

    //  Prescription Section
    @FXML private ComboBox<Resident> residentCombo;
    @FXML private TextField medicineField;
    @FXML private TextField doseField;
    @FXML private ComboBox<String> timeBox;
    @FXML private ListView<String> prescriptionList;
    @FXML private Label statusLabel;

    //  Patient Management Section
    @FXML private TableView<Resident> patientTable;
    @FXML private TableColumn<Resident, String> colPatientId;
    @FXML private TableColumn<Resident, String> colPatientName;
    @FXML private TableColumn<Resident, String> colPatientGender;
    @FXML private TableColumn<Resident, String> colPatientRoom;
    @FXML private TableColumn<Resident, String> colPatientBed;

    //  All Prescriptions Section
    @FXML private TableView<PrescriptionRow> allPrescriptionsTable;
    @FXML private TableColumn<PrescriptionRow, String> colResidentAll;
    @FXML private TableColumn<PrescriptionRow, String> colDoctorAll;
    @FXML private TableColumn<PrescriptionRow, String> colMedicineAll;
    @FXML private TableColumn<PrescriptionRow, String> colDoseAll;
    @FXML private TableColumn<PrescriptionRow, String> colTimeAll;

    private final CareHomeService service = CareHomeService.getInstance();
    private Doctor loggedDoctor;


    //  LOGIN INITIALIZATION
    /** Called from LoginController after successful login. */
    public void setDoctor(Doctor doctor) {
        this.loggedDoctor = doctor;

        if (statusLabel != null)
            statusLabel.setText("Logged in as: " + doctor.getName() + " (" + doctor.getId() + ")");

        initPatients();
        initTimeBox();
        refreshAllPrescriptionsTable();
    }


    //  DROPDOWN INITIALIZATION

    private void initPatients() {
        List<Resident> residents = new ArrayList<>(service.getAllResidents());
        ObservableList<Resident> data = FXCollections.observableArrayList(residents);

        // Populate resident dropdown
        if (residentCombo != null) {
            residentCombo.setItems(data);

            // Pretty labels in combo
            residentCombo.setCellFactory(lv -> new ListCell<>() {
                @Override
                protected void updateItem(Resident r, boolean empty) {
                    super.updateItem(r, empty);
                    setText(empty || r == null ? null : r.getName() + " (" + r.getId() + ")");
                }
            });
            residentCombo.setButtonCell(new ListCell<>() {
                @Override
                protected void updateItem(Resident r, boolean empty) {
                    super.updateItem(r, empty);
                    setText(empty || r == null ? null : r.getName() + " (" + r.getId() + ")");
                }
            });
        }

        // Populate patient table
        if (patientTable != null) {
            patientTable.setItems(data);
            colPatientId.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getId()));
            colPatientName.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getName()));
            colPatientGender.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getGender().toString()));
            colPatientRoom.setCellValueFactory(c -> {
                Room room = null;
                for (Room r : service.getAllRooms()) {
                    for (Bed b : r.getBeds()) {
                        if (!b.isVacant() && b.peekResident() != null && b.peekResident().equals(c.getValue())) {
                            room = r;
                            break;
                        }
                    }
                    if (room != null) break;
                }
                return new javafx.beans.property.SimpleStringProperty(
                        (room != null) ? String.valueOf(room.getNumber()) : "N/A");
            });

            colPatientBed.setCellValueFactory(c -> {
                Bed bed = null;
                for (Room r : service.getAllRooms()) {
                    for (Bed b : r.getBeds()) {
                        if (!b.isVacant() && b.peekResident() != null && b.peekResident().equals(c.getValue())) {
                            bed = b;
                            break;
                        }
                    }
                    if (bed != null) break;
                }
                return new javafx.beans.property.SimpleStringProperty(
                        (bed != null) ? String.valueOf(bed.getNumber()) : "N/A");
            });
        }
    }

    private void initTimeBox() {
        ObservableList<String> times = FXCollections.observableArrayList();
        for (int h = 0; h < 24; h++) {
            for (int m = 0; m < 60; m += 30) {
                times.add(String.format("%02d:%02d", h, m));
            }
        }
        if (timeBox != null)
            timeBox.setItems(times);
    }


    //  PRESCRIPTION HANDLING


    @FXML
    private void handleAddPrescription() {
        try {
            if (loggedDoctor == null || !service.isRostered(loggedDoctor, LocalDateTime.now())) {
                showAlert(Alert.AlertType.ERROR, "Permission Denied",
                        "You are not currently rostered to prescribe medicine. Please contact administration.");
                return;
            }

            Resident resident = residentCombo.getSelectionModel().getSelectedItem();
            if (resident == null) {
                showAlert(Alert.AlertType.WARNING, "No Resident", "Please select a resident first.");
                return;
            }

            String med = medicineField.getText().trim();
            String dose = doseField.getText().trim();
            String timeStr = timeBox.getSelectionModel().getSelectedItem();

            if (med.isEmpty() || dose.isEmpty() || timeStr == null || timeStr.isEmpty()) {
                showAlert(Alert.AlertType.WARNING, "Input Required", "Please fill in medicine, dose, and select a time.");
                return;
            }

            LocalTime time = LocalTime.parse(timeStr);

            //  Reuse prescription by same doctor for same resident if exists
            List<Prescription> existingList = service.getPrescriptionsForResident(resident.getId());
            Prescription target = null;
            for (Prescription p : existingList) {
                if (p.getDoctorId().equals(loggedDoctor.getId())) {
                    target = p;
                    break;
                }
            }

            if (target == null) {
                target = new Prescription(loggedDoctor.getId(), resident.getId());
                target.addMedicine(med, time, dose);
                service.addPrescription(loggedDoctor, resident.getId(), target);
            } else {
                target.addMedicine(med, time, dose);
            }

            refreshPrescriptionList(resident);
            refreshAllPrescriptionsTable();
            clearPrescriptionForm();

            showAlert(Alert.AlertType.INFORMATION, "Added", "Prescription added successfully for " + resident.getName() + ".");

        } catch (Exception e) {
            String message = (e.getMessage() == null || e.getMessage().isBlank())
                    ? e.toString()
                    : e.getMessage();
            showAlert(Alert.AlertType.ERROR, "Error Adding", message);
            e.printStackTrace();
        }
    }

    @FXML
    private void handleEditPrescription() {
        String selectedLine = prescriptionList.getSelectionModel().getSelectedItem();

        if (selectedLine == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a prescription entry first.");
            return;
        }

        String trimmed = selectedLine.trim();

        if (trimmed.isEmpty() || trimmed.toLowerCase().startsWith("prescription #")) {
            showAlert(Alert.AlertType.WARNING, "Invalid Selection", "Please select a medicine entry, not the header line.");
            return;
        }


        Resident resident = residentCombo.getSelectionModel().getSelectedItem();
        if (resident == null) {
            showAlert(Alert.AlertType.WARNING, "No Resident", "Please select a resident first.");
            return;
        }

        List<Prescription> prescriptions = service.getPrescriptionsForResident(resident.getId());
        if (prescriptions.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "No Prescriptions", "This resident has no prescriptions.");
            return;
        }

        String medName = selectedLine.replace("•", "").trim().split(" - ")[0].trim();
        String timePart = selectedLine.split(" at ")[1].trim();
        LocalTime oldTime = LocalTime.parse(timePart);

        Dialog<String[]> dialog = new Dialog<>();
        dialog.setTitle("Edit Prescription");
        dialog.setHeaderText("Update Dose or Time");

        ButtonType confirmBtn = new ButtonType("Update", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(confirmBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20, 150, 10, 10));

        TextField doseField = new TextField();
        doseField.setPromptText("New Dose (e.g. 250mg)");
        TextField timeField = new TextField();
        timeField.setPromptText("New Time (e.g. 14:00)");

        grid.add(new Label("Dose:"), 0, 0);
        grid.add(doseField, 1, 0);
        grid.add(new Label("Time:"), 0, 1);
        grid.add(timeField, 1, 1);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == confirmBtn) {
                return new String[]{doseField.getText(), timeField.getText()};
            }
            return null;
        });

        dialog.showAndWait().ifPresent(result -> {
            try {
                String newDose = result[0].trim();
                String newTimeStr = result[1].trim();
                if (newDose.isEmpty() || newTimeStr.isEmpty()) {
                    showAlert(Alert.AlertType.WARNING, "Input Required", "Please fill in both fields.");
                    return;
                }

                LocalTime newTime = LocalTime.parse(newTimeStr);
                Prescription p = prescriptions.get(0);
                p.updateMedicine(medName, oldTime, newDose, newTime);

                refreshPrescriptionList(resident);
                refreshAllPrescriptionsTable();
                showAlert(Alert.AlertType.INFORMATION, "Updated", "Prescription updated successfully!");

            } catch (Exception e) {
                String msg = (e.getMessage() == null || e.getMessage().isBlank()) ? e.toString() : e.getMessage();
                showAlert(Alert.AlertType.ERROR, "Error Editing", msg);
                e.printStackTrace();
            }
        });
    }

    @FXML
    private void handleRemovePrescription() {
        String selectedLine = prescriptionList.getSelectionModel().getSelectedItem();

        if (selectedLine == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a prescription entry first.");
            return;
        }

        String trimmed = selectedLine.trim();

        if (trimmed.isEmpty() || trimmed.toLowerCase().startsWith("prescription #")) {
            showAlert(Alert.AlertType.WARNING, "Invalid Selection", "Please select a medicine entry, not the header line.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Removal");
        confirm.setHeaderText("Remove Prescription");
        confirm.setContentText("Are you sure you want to remove this medicine?");
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    Resident resident = residentCombo.getSelectionModel().getSelectedItem();
                    if (resident == null) throw new IllegalStateException("No resident selected.");

                    String medName = selectedLine.replace("•", "").trim().split(" - ")[0].trim();
                    LocalTime time = LocalTime.parse(selectedLine.split(" at ")[1].trim());

                    List<Prescription> prescriptions = service.getPrescriptionsForResident(resident.getId());
                    if (prescriptions.isEmpty()) throw new IllegalStateException("No prescriptions found.");

                    Prescription p = prescriptions.get(0);
                    p.removeMedicine(medName, time);

                    refreshPrescriptionList(resident);
                    refreshAllPrescriptionsTable();
                    showAlert(Alert.AlertType.INFORMATION, "Removed", "Prescription removed successfully!");

                } catch (Exception e) {
                    String msg = (e.getMessage() == null || e.getMessage().isBlank()) ? e.toString() : e.getMessage();
                    showAlert(Alert.AlertType.ERROR, "Error Removing", msg);
                    e.printStackTrace();
                }
            }
        });
    }

    private void refreshPrescriptionList(Resident resident) {
        prescriptionList.getItems().clear();

        List<Prescription> prescriptions = service.getPrescriptionsForResident(resident.getId());
        if (prescriptions == null || prescriptions.isEmpty()) {
            prescriptionList.getItems().add("No prescriptions for " + resident.getName());
            return;
        }

        int count = 1;
        for (Prescription p : prescriptions) {
            Staff doctor = service.getStaff(p.getDoctorId());
            String doctorName = (doctor != null) ? doctor.getName() : "Unknown Doctor";

            prescriptionList.getItems().add(
                    String.format(" Prescription #%d — %s (%s) (by %s)",
                            count++, resident.getName(), resident.getId(), doctorName)
            );

            for (var entry : p.getSchedule().entrySet()) {
                String med = entry.getKey();
                for (var timeDose : entry.getValue().entrySet()) {
                    LocalTime time = timeDose.getKey();
                    String dose = timeDose.getValue();
                    prescriptionList.getItems().add(
                            String.format("   • %s - %s at %s", med, dose, time)
                    );
                }
            }
            prescriptionList.getItems().add("");
        }
    }

    //  ALL PRESCRIPTIONS TABLE

    private void refreshAllPrescriptionsTable() {
        if (allPrescriptionsTable == null) return;

        List<PrescriptionRow> rows = new ArrayList<>();
        var fmt = java.time.format.DateTimeFormatter.ofPattern("HH:mm");

        for (Resident res : service.getAllResidents()) {
            List<Prescription> presList = service.getPrescriptionsForResident(res.getId());
            for (Prescription p : presList) {
                Staff doctor = service.getStaff(p.getDoctorId());
                String doctorName = (doctor != null) ? doctor.getName() : "Unknown Doctor";

                for (var medEntry : p.getSchedule().entrySet()) {
                    String medicine = medEntry.getKey();
                    for (var timeDose : medEntry.getValue().entrySet()) {
                        rows.add(new PrescriptionRow(
                                res.getName(),
                                doctorName,
                                medicine,
                                timeDose.getValue(),
                                timeDose.getKey().format(fmt)
                        ));
                    }
                }
            }
        }

        ObservableList<PrescriptionRow> data = FXCollections.observableArrayList(rows);

        colResidentAll.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().residentName));
        colDoctorAll.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().doctorName));
        colMedicineAll.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().medicine));
        colDoseAll.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().dose));
        colTimeAll.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().time));

        allPrescriptionsTable.setItems(data);
    }


    //  PATIENT DISCHARGE

    @FXML
    private void handleDischargePatient() {
        Resident selected = patientTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a patient to discharge.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Discharge");
        confirm.setHeaderText("Are you sure you want to discharge this patient?");
        confirm.setContentText(selected.getName());
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    // Find assigned room and bed
                    Room assignedRoom = null;
                    Bed assignedBed = null;

                    for (Room room : service.getAllRooms()) {
                        for (Bed bed : room.getBeds()) {
                            if (!bed.isVacant() && bed.peekResident() != null && bed.peekResident().equals(selected)) {
                                assignedRoom = room;
                                assignedBed = bed;
                                break;
                            }
                        }
                        if (assignedRoom != null) break;
                    }

                    if (assignedRoom == null || assignedBed == null) {
                        showAlert(Alert.AlertType.ERROR, "Error", "Resident is not assigned to any room or bed.");
                        return;
                    }

                    service.dischargeResident(loggedDoctor, assignedRoom.getNumber(), assignedBed.getNumber());
                    showAlert(Alert.AlertType.INFORMATION, "Discharged",
                            selected.getName() + " has been successfully discharged.");
                    initPatients();

                } catch (Exception e) {
                    showAlert(Alert.AlertType.ERROR, "Error", e.getMessage());
                }
            }
        });
    }


    //  UTILITIES

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void clearPrescriptionForm() {
        if (medicineField != null) medicineField.clear();
        if (doseField != null) doseField.clear();
        if (timeBox != null) timeBox.getSelectionModel().clearSelection();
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
            if (statusLabel != null)
                statusLabel.setText("Failed to logout: " + e.getMessage());
        }
    }

    // DATA CLASS
    public static class PrescriptionRow {
        String residentName, doctorName, medicine, dose, time;
        public PrescriptionRow(String r, String d, String m, String ds, String t) {
            residentName = r;
            doctorName = d;
            medicine = m;
            dose = ds;
            time = t;
        }
    }

//  DATABASE SAVE (JDBC)

    @FXML
    private void handleSaveToDatabase() {
        try {
            service.saveToDatabase();
            showAlert(Alert.AlertType.INFORMATION,
                    "Database Save",
                    " All prescriptions and data saved successfully to carehome.db");
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR,
                    "Save Failed",
                    "Error saving to database: " + e.getMessage());
        }
    }

}
