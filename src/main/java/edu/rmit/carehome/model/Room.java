package edu.rmit.carehome.model;

import edu.rmit.carehome.exception.NotFoundException;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Represents a room in the care home containing multiple beds.
 */
public class Room implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final int number;
    private final List<Bed> beds = new ArrayList<>();

    public Room(int number, int bedCount) {
        if (number <= 0) {
            throw new IllegalArgumentException("Room number must be positive");
        }
        if (bedCount <= 0) {
            throw new IllegalArgumentException("Room must have at least one bed");
        }
        this.number = number;
        for (int i = 1; i <= bedCount; i++) {
            beds.add(new Bed(i, this)); // each bed knows its parent room
        }
    }

    /** Get room number */
    public int getNumber() {
        return number;
    }

    /** Get all beds */
    public List<Bed> getBeds() {
        return beds;
    }

    /** Find the first vacant bed */
    public Bed findVacantBed() {
        return beds.stream().filter(Bed::isVacant).findFirst().orElse(null);
    }

    /** Check if a bed is occupied */
    public boolean isBedOccupied(int bedNumber) {
        Bed bed = getBed(bedNumber);
        return !bed.isVacant();
    }

    /** Assign a resident to a bed */
    public void admitResidentToBed(int bedNumber, Resident resident) {
        Bed bed = getBed(bedNumber);
        bed.assignResident(resident);
    }

    /** Discharge a resident from a bed */
    public void dischargeResidentFromBed(int bedNumber) {
        Bed bed = getBed(bedNumber);
        bed.removeResident();
    }

    /** Get the resident in a bed */
    public Resident getResident(int bedNumber) {
        Bed bed = getBed(bedNumber);
        return bed.isVacant() ? null : bed.getResident();
    }

    /** Get bed by number safely */
    public Bed getBed(int bedNumber) {
        if (bedNumber < 1 || bedNumber > beds.size()) {
            throw new NotFoundException("No bed " + bedNumber + " in room " + number);
        }
        return beds.get(bedNumber - 1);
    }

    /** Summary  */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("Room " + number + " (" + beds.size() + " beds)\n");
        for (Bed bed : beds) {
            sb.append("   ").append(bed).append("\n");
        }
        return sb.toString();
    }

    /** Detailed string with resident IDs */
    public String toDetailedString() {
        StringBuilder sb = new StringBuilder("Room " + number + " details:\n");
        for (Bed bed : beds) {
            sb.append("   Bed ").append(bed.getNumber()).append(" -> ");
            if (bed.isVacant()) {
                sb.append("vacant\n");
            } else {
                Resident r = bed.getResident();
                sb.append(r.getName()).append(" (ID: ").append(r.getId()).append(")\n");
            }
        }
        return sb.toString();
    }

    //  Equality & Hashing
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Room room)) return false;
        return number == room.number;
    }

    @Override
    public int hashCode() {
        return Objects.hash(number);
    }
}
