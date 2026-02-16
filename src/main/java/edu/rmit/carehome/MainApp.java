package edu.rmit.carehome;

import edu.rmit.carehome.service.CareHomeService;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Main entry point for the CareHome Management System (JavaFX Application).
 * Responsibilities:
 *  - Initializes the CareHomeService backend and ensures a single global instance.
 *  - Loads existing data from the SQLite database (carehome.db) at startup.
 *  - Automatically bootstraps default data (staff, wards, residents, etc.) if the database is empty or missing.
 *  - Provides automatic persistence by saving bootstrapped defaults back into the database.
 *  - Loads and displays the login screen (login.fxml) as the initial UI.
 * This class serves as the launcher and orchestrator for the overall application lifecycle,
 * ensuring that the system starts in a valid state regardless of prior database availability.
 * It also exposes a static reference to the primaryStage for other controllers to use when
 * switching between scenes (e.g., dashboards, login view).
 */

public class MainApp extends Application {

    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws Exception {
        primaryStage = stage;

        // Initialize the CareHome backend
        CareHomeService svc = CareHomeService.getInstance();

        try {
            // Try loading from existing database
            System.out.println(" Loading CareHome data from database...");
            svc.loadFromDatabase();

            // If DB was empty, bootstrap defaults once
            if (svc.getAllStaff().isEmpty() || svc.getAllWards().isEmpty()) {
                System.out.println("⚠ Database empty — bootstrapping default data.");
                svc.ensureBootstrapDefaults();
                svc.saveToDatabase(); // persist defaults so next load has data
            } else {
                System.out.println(" Database load successful.");
            }
        } catch (Exception e) {
            System.err.println(" Database load failed: " + e.getMessage());
            System.out.println(" Bootstrapping fresh defaults...");
            svc.ensureBootstrapDefaults();
            svc.saveToDatabase();
        }

        // Load login screen
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/login.fxml"));
        Scene scene = new Scene(loader.load());

        stage.setTitle("CareHome System - Login");
        stage.setScene(scene);
        stage.setResizable(true);
        stage.show();
    }

    /** Returns the primary JavaFX stage for global access. */
    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    public static void main(String[] args) {
        launch();
    }
}
