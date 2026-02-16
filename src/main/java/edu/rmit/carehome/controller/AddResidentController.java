package edu.rmit.carehome.controller;

import edu.rmit.carehome.model.Gender;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.collections.FXCollections;

/**
 * Controller for Add Resident dialog form.
 */
public class AddResidentController {

    @FXML private TextField nameField;
    @FXML private ComboBox<String> genderBox;
    @FXML private TextField ageField;
    @FXML private TextField roomField;
    @FXML private TextField bedField;

    /**
     * Initializes gender combo box.
     */
    @FXML
    public void initialize() {
        genderBox.setItems(FXCollections.observableArrayList("Male", "Female"));
    }

    /**
     * Collects and validates form input.
     */
    public ResidentFormData getFormData() throws IllegalArgumentException {
        String name = nameField.getText().trim();
        String gender = genderBox.getValue();
        String ageStr = ageField.getText().trim();
        String roomStr = roomField.getText().trim();
        String bedStr = bedField.getText().trim();

        if (name.isEmpty() || gender == null || ageStr.isEmpty() || roomStr.isEmpty() || bedStr.isEmpty())
            throw new IllegalArgumentException("All fields are required.");

        int age, room, bed;
        try {
            age = Integer.parseInt(ageStr);
            room = Integer.parseInt(roomStr);
            bed = Integer.parseInt(bedStr);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Age, Room, and Bed must be numbers.");
        }

        Gender g = gender.equalsIgnoreCase("Male") ? Gender.MALE : Gender.FEMALE;

        return new ResidentFormData(name, g, age, room, bed);
    }

    public static class ResidentFormData {
        public final String name;
        public final Gender gender;
        public final int age;
        public final int room;
        public final int bed;

        public ResidentFormData(String n, Gender g, int a, int r, int b) {
            this.name = n;
            this.gender = g;
            this.age = a;
            this.room = r;
            this.bed = b;
        }
    }
}
