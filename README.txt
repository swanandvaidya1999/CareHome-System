============================================================
                   CAREHOME MANAGEMENT SYSTEM
============================================================

Author: Swanand Vaidya
Course: Advanced Programming in Java Assignment 2
Student Id - s4117812

1. OVERVIEW

The CareHome Management System is a JavaFX-based desktop application
that simulates the digital operations of a residential care facility.

The system provides three dedicated dashboards:
  • Manager Dashboard
  • Doctor Dashboard
  • Nurse Dashboard

Each dashboard exposes functionality specific to the user’s role.
The system supports adding residents, managing staff and shifts,
administering medicines, viewing wards and rooms visually, and
storing persistent data using an embedded SQLite database.

2. FEATURES

MANAGER DASHBOARD
 • Add, view, and manage staff members (Manager, Doctor, Nurse)
 • Assign and review staff shifts with rule validation
 • Add new residents with gender-based room validation
 • Visualize all wards, rooms, and beds with color indicators:
      - Blue = Male occupied bed
      - Red  = Female occupied bed
      - White = Vacant bed
 • Review compliance and activity logs
 • Save and automatically loads the database snapshots

DOCTOR DASHBOARD
 • View all residents and medical details
 • Create and manage prescriptions for residents
 • Assign medicines and dosage schedules
 • View previous logs of medical actions

NURSE DASHBOARD
 • View residents in the assigned ward
 • Administer medicines to residents
 • Move residents between rooms and beds safely
 • View ward layout in a live visual map
 • Save data snapshots to the database

4. DESIGN AND ARCHITECTURE

CORE DESIGN PRINCIPLES:
 • Single Responsibility: Each class has a well-defined purpose.
 • Singleton Pattern: CareHomeService provides a central shared
   instance for all data operations and business logic.
 • Reusability: Core logic is abstracted from UI controllers.
 • Persistence Layer: SQLite used for reliable local data storage.
 • Consistent Styling: Shared CSS (theme.css) ensures a unified look
   across all dashboards.

PACKAGE ROLES:
 • controller: UI controllers for JavaFX scenes
 • db: Handles database connection and schema migration
 • exception: Custom exceptions for validation and logic enforcement
 • model: Domain classes for system entities
 • service: Contains CareHomeService 

5. HOW TO RUN


REQUIREMENTS:
 • Java JDK 17 or newer 
 • Maven 3.8+ 
 • Internet connection 

Run in IntelliJ IDEA 

1. Open the project folder in IntelliJ IDEA.
2. When prompted, let IntelliJ import it as a Maven project.
3. Ensure the Project SDK is set to Java 17 or higher:
      File → Project Structure  Project SDK
4. IntelliJ automatically uses the dependencies from pom.xml
   (JavaFX, SQLite, Jackson, SLF4J, JUnit).
5. Run the application:
      Right-click on `MainApp.java` Run 'MainApp'
6. The login screen will appear with three default users:

      Manager : M1 / manager123
      Doctor  : D1 / doctor123
      Nurse   : N1 / nurse123


6. DATABASE AND DATA PERSISTENCE

The system uses SQLite (carehome.db) for data persistence.

Tables included:
 staff, ward, room, resident, shift, prescription,
 prescription_item, administration, action_log, bed_assignment.

Snapshot saving:
 - On each "Save to DB" action, the system clears and rewrites all
   tables to capture a complete, consistent snapshot of the current
   state.

SchemaMigrator ensures the schema is always up to date when the
application starts.


7. USER INTERFACE

The user interface is built with JavaFX and styled with theme.css.

Visual Design:
 - Light, professional color scheme
 - Consistent typography (Segoe UI / Arial)
 - Hover and pressed effects for buttons
 - Distinct color-coded bed states:
      Blue   = Male Occupied
      Red    = Female Occupied
      White  = Vacant

Each dashboard (manager.fxml, doctor.fxml, nurse.fxml) follows a
consistent layout hierarchy using VBox, HBox, and GridPane
structures.

8. TESTING

Unit tests are located under:
   src/test/java/edu/rmit/carehome/

Test files:
 - CareHomeServiceTest.java
 - CareHomeServiceManagerTest.java
 - CareHomeServiceResidentTest.java

These tests validate core service logic, resident handling,
and manager-level operations to ensure consistent state management.

Manual testing was performed on all dashboards for:
 - Resident addition and movement
 - Shift assignment
 - Prescription creation
 - Medicine administration
 - Database load/save verification


9. DEPENDENCIES

MAVEN CONFIGURATION (pom.xml)

This project is built using Maven for dependency management and build automation.

The file pom.xml located in the project root defines:
 - Project group and artifact identifiers
 - Java source and target compatibility (Java 17)
 - All dependencies for JavaFX, SQLite, Jackson, and testing
 - Plugins for JUnit testing and JavaFX runtime integration

Key dependencies defined in pom.xml:
  - org.openjfx:javafx-controls / fxml / graphics / base  (JavaFX GUI)
  - org.xerial:sqlite-jdbc                                (Database)
  - com.fasterxml.jackson.core:jackson-databind           (JSON serialization)
  - org.junit.jupiter:junit-jupiter                       (Testing)
  - org.slf4j:slf4j-simple                                (Logging)

Plugins:
  - maven-surefire-plugin : Runs JUnit 5 tests
  - javafx-maven-plugin   : Enables running the app via Maven

To run the program directly through Maven:
   mvn javafx:run

This will automatically download all dependencies and launch
the application using the main class:
   edu.rmit.carehome.MainApp


10. WARNINGS AND NOTES

If you see:
 "SLF4J: Failed to load class 'org.slf4j.impl.StaticLoggerBinder'"
It means logging is defaulting to a no-operation mode. This does not
affect functionality.


11. ACKNOWLEDGEMENTS


The project demonstrates:
 - Object-oriented design
 - MVC pattern application
 - GUI programming with JavaFX
 - Data persistence with SQLite
 - Software refactoring and maintainability principles


