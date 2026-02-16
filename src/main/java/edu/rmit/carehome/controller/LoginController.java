package edu.rmit.carehome.controller;

import edu.rmit.carehome.MainApp;
import edu.rmit.carehome.model.*;
import edu.rmit.carehome.service.CareHomeService;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

/**
 * Handles login logic and  transition to the appropriate dashboard.
 */
public class LoginController {

    @FXML private TextField staffIdField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    private final CareHomeService service = CareHomeService.getInstance();

    /**
     * Handles login button click.
     * Verifies credentials and opens the correct dashboard (Manager, Doctor, or Nurse).
     */
    @FXML
    private void handleLogin(ActionEvent event) {
        String id = staffIdField.getText().trim();
        String pwd = passwordField.getText().trim();

        // === Validation ===
        if (id.isEmpty() || pwd.isEmpty()) {
            errorLabel.setText("Please enter both ID and password.");
            return;
        }

        Staff staff = service.getStaff(id);
        if (staff == null) {
            errorLabel.setText("No staff found with ID: " + id);
            return;
        }

        if (!staff.getPassword().equals(pwd)) {
            errorLabel.setText("Incorrect password.");
            return;
        }

        // === Routing based on staff type ===
        try {
            FXMLLoader loader;
            Scene scene;
            Stage stage = MainApp.getPrimaryStage();


            //  MANAGER DASHBOARD

            if (staff instanceof Manager manager) {
                loader = new FXMLLoader(getClass().getResource("/manager.fxml"));
                scene = new Scene(loader.load());
                stage.setScene(scene);
                stage.setTitle("CareHome Dashboard - Manager");

                ManagerController controller = loader.getController();
                controller.setManager(manager); // Optional if you want manager-specific logic
            }


            //  DOCTOR DASHBOARD

            else if (staff instanceof Doctor doctor) {
                loader = new FXMLLoader(getClass().getResource("/doctor.fxml"));
                scene = new Scene(loader.load());
                stage.setScene(scene);
                stage.setTitle("CareHome Dashboard - Doctor");

                DoctorController controller = loader.getController();
                controller.setDoctor(doctor);
            }

            //  NURSE DASHBOARD
            else if (staff instanceof Nurse nurse) {
                loader = new FXMLLoader(getClass().getResource("/nurse.fxml"));
                scene = new Scene(loader.load());
                stage.setScene(scene);
                stage.setTitle("CareHome Dashboard - Nurse");

                NurseController controller = loader.getController();
                controller.setNurse(nurse); // Optional if you have a setNurse method
            }

            //  UNKNOWN ROLE
            else {
                errorLabel.setText("Unknown staff role: " + staff.getRole());
                return;
            }

            stage.show();

        } catch (Exception e) {
            e.printStackTrace();
            errorLabel.setText("Failed to open dashboard: " + e.getMessage());
        }
    }
}
