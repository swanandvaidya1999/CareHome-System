package edu.rmit.carehome.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents a resident in the care home.
 * Each resident has a unique ID that never changes.
 */
public class Resident implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String id;
    private String name;
    private Gender gender;
    private int age;

    // Added fields
    private Room room;
    private Bed bed;


    public Resident(String name, Gender gender, int age) {
        validate(name, gender, age);
        this.id = UUID.randomUUID().toString();
        this.name = name.trim();
        this.gender = gender;
        this.age = age;
    }


    public Resident(String id, String name, Gender gender, int age) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Resident ID cannot be empty");
        }
        validate(name, gender, age);
        this.id = id.trim();
        this.name = name.trim();
        this.gender = gender;
        this.age = age;
    }

    //  Validation helper
    private void validate(String name, Gender gender, int age) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Resident name cannot be empty");
        }
        if (gender == null) {
            throw new IllegalArgumentException("Resident gender cannot be null");
        }
        if (age < 0 || age > 130) {
            throw new IllegalArgumentException("Resident age must be between 0 and 130");
        }
    }

    public String getId() { return id; }

    public String getName() { return name; }
    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Resident name cannot be empty");
        }
        this.name = name.trim();
    }

    public Gender getGender() { return gender; }
    public void setGender(Gender gender) {
        if (gender == null) {
            throw new IllegalArgumentException("Resident gender cannot be null");
        }
        this.gender = gender;
    }

    public int getAge() { return age; }
    public void setAge(int age) {
        if (age < 0 || age > 110) {
            throw new IllegalArgumentException("Resident age must be between 0 and 130");
        }
        this.age = age;
    }

    public Room getRoom() {
        return room;
    }

    public void setRoom(Room room) {
        this.room = room;
    }

    public Bed getBed() {
        return bed;
    }

    public void setBed(Bed bed) {
        this.bed = bed;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Resident resident)) return false;
        return Objects.equals(id, resident.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return "Resident{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", gender=" + gender +
                ", age=" + age +
                ", room=" + (room != null ? room.getNumber() : "N/A") +
                ", bed=" + (bed != null ? bed.getNumber() : "N/A") +
                '}';
    }
}
