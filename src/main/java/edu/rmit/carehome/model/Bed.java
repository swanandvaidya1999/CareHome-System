package edu.rmit.carehome.model;

import edu.rmit.carehome.exception.BedOccupiedException;
import edu.rmit.carehome.exception.BedVacantException;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Represents a bed within a specific room in the care home.
 */
public class Bed implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final int number;   // bed number inside the room
    private final Room room;    // reference to parent room
    private Resident resident;  // null if vacant

    public Bed(int number, Room room) {
        if (number <= 0) {
            throw new IllegalArgumentException("Bed number must be positive");
        }
        if (room == null) {
            throw new IllegalArgumentException("Room cannot be null");
        }
        this.number = number;
        this.room = room;
    }


    public int getNumber() {
        return number;
    }


    public int getRoomNumber() {
        return room.getNumber();
    }


    public Room getRoom() {
        return room;
    }


    public Resident getResident() {
        if (resident == null) {
            throw new BedVacantException("Bed " + number + " in Room " + room.getNumber() + " is vacant");
        }
        return resident;
    }

    public boolean isVacant() {
        return resident == null;
    }

    public void assignResident(Resident r) {
        if (!isVacant()) {
            throw new BedOccupiedException("Bed " + number + " in Room " + room.getNumber() + " already occupied");
        }
        this.resident = Objects.requireNonNull(r, "Resident cannot be null");
    }

    public void removeResident() {
        if (isVacant()) {
            throw new BedVacantException("Bed " + number + " in Room " + room.getNumber() + " is already vacant");
        }
        this.resident = null;
    }

    public Resident peekResident() {
        return resident; // may be null if vacant
    }

    @Override
    public String toString() {
        return "Room " + room.getNumber() +
                " Bed " + number + " -> " +
                (resident == null ? "vacant"
                        : resident.getName() + " (ID: " + resident.getId() + ")");
    }

    // Equality & Hashing
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Bed bed)) return false;
        return number == bed.number && room.getNumber() == bed.room.getNumber();
    }

    @Override
    public int hashCode() {
        return Objects.hash(number, room.getNumber());
    }
}
