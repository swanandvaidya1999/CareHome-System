package edu.rmit.carehome.model;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalTime;
import java.util.*;

/**
 * Represents a prescription: medicines + doses + times.
 * Example: Paracetamol 500mg at 10:00 and 18:00.
 */
public class Prescription implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String doctorId;
    private final String residentId;

    // medicine name
    private final Map<String, Map<LocalTime, String>> schedule = new HashMap<>();

    public Prescription(String doctorId, String residentId) {
        if (doctorId == null || doctorId.isBlank()) {
            throw new IllegalArgumentException("Doctor ID cannot be null or blank");
        }
        if (residentId == null || residentId.isBlank()) {
            throw new IllegalArgumentException("Resident ID cannot be null or blank");
        }
        this.doctorId = doctorId;
        this.residentId = residentId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getResidentId() {
        return residentId;
    }

    /**
     * Add a new medicine schedule entry.
     */
    public void addMedicine(String name, LocalTime time, String dose) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Medicine name cannot be null or blank");
        }
        if (time == null) {
            throw new IllegalArgumentException("Time cannot be null");
        }
        if (dose == null || dose.isBlank()) {
            throw new IllegalArgumentException("Dose cannot be null or blank");
        }

        schedule
                .computeIfAbsent(name, k -> new HashMap<>())
                .put(time, dose);
    }


    public void updateMedicine(String medicineName, LocalTime oldTime, String newDose, LocalTime newTime) {
        if (medicineName == null || medicineName.isBlank())
            throw new IllegalArgumentException("Medicine name cannot be null or blank");
        if (newDose == null || newDose.isBlank())
            throw new IllegalArgumentException("Dose cannot be null or blank");
        if (newTime == null)
            throw new IllegalArgumentException("Time cannot be null");

        Map<LocalTime, String> timeMap = schedule.get(medicineName);
        if (timeMap == null || timeMap.isEmpty()) {
            throw new IllegalArgumentException("Medicine not found: " + medicineName);
        }

        timeMap.remove(oldTime);
        timeMap.put(newTime, newDose);

        // If all times removed for a medicine, remove medicine key
        if (timeMap.isEmpty()) {
            schedule.remove(medicineName);
        } else {
            schedule.put(medicineName, timeMap);
        }
    }

    /**
     * Remove a specific medicine at a given time.
     */
    public void removeMedicine(String medicineName, LocalTime time) {
        if (medicineName == null || medicineName.isBlank())
            throw new IllegalArgumentException("Medicine name cannot be null or blank");

        Map<LocalTime, String> timeMap = schedule.get(medicineName);
        if (timeMap == null)
            throw new IllegalArgumentException("Medicine not found: " + medicineName);

        timeMap.remove(time);

        if (timeMap.isEmpty()) {
            schedule.remove(medicineName);
        }
    }


    public Map<String, Map<LocalTime, String>> getSchedule() {
        return schedule;
    }


    public Map<String, Map<LocalTime, String>> getScheduleCopy() {
        Map<String, Map<LocalTime, String>> copy = new HashMap<>();
        for (var entry : schedule.entrySet()) {
            copy.put(entry.getKey(), Collections.unmodifiableMap(new HashMap<>(entry.getValue())));
        }
        return Collections.unmodifiableMap(copy);
    }

    @Override
    public String toString() {
        return "Prescription{" +
                "residentId='" + residentId + '\'' +
                ", doctorId='" + doctorId + '\'' +
                ", schedule=" + schedule +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Prescription that)) return false;
        return Objects.equals(doctorId, that.doctorId)
                && Objects.equals(residentId, that.residentId)
                && Objects.equals(schedule, that.schedule);
    }

    @Override
    public int hashCode() {
        return Objects.hash(doctorId, residentId, schedule);
    }
}
