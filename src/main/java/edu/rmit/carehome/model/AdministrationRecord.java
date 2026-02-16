package edu.rmit.carehome.model;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Record of a prescription being administered to a resident.
 */
public class AdministrationRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String residentId;
    private final String medicine;
    private final String dose;
    private final LocalDateTime time;
    private final String staffId;

    public AdministrationRecord(String residentId,
                                String medicine,
                                String dose,
                                LocalDateTime time,
                                String staffId) {
        if (residentId == null || residentId.isBlank()) {
            throw new IllegalArgumentException("Resident ID cannot be null or blank");
        }
        if (medicine == null || medicine.isBlank()) {
            throw new IllegalArgumentException("Medicine name cannot be null or blank");
        }
        if (dose == null || dose.isBlank()) {
            throw new IllegalArgumentException("Dose cannot be null or blank");
        }
        if (time == null) {
            throw new IllegalArgumentException("Time cannot be null");
        }
        if (staffId == null || staffId.isBlank()) {
            throw new IllegalArgumentException("Staff ID cannot be null or blank");
        }

        this.residentId = residentId;
        this.medicine = medicine;
        this.dose = dose;
        this.time = time;
        this.staffId = staffId;
    }

    public String getResidentId() {
        return residentId;
    }

    public String getMedicine() {
        return medicine;
    }

    public String getDose() {
        return dose;
    }

    public LocalDateTime getTime() {
        return time;
    }

    public String getStaffId() {
        return staffId;
    }

    @Override
    public String toString() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        return "AdministrationRecord{" +
                "residentId='" + residentId + '\'' +
                ", medicine='" + medicine + '\'' +
                ", dose='" + dose + '\'' +
                ", time=" + time.format(fmt) +
                ", staffId='" + staffId + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AdministrationRecord that)) return false;
        return Objects.equals(residentId, that.residentId) &&
                Objects.equals(medicine, that.medicine) &&
                Objects.equals(dose, that.dose) &&
                Objects.equals(time, that.time) &&
                Objects.equals(staffId, that.staffId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(residentId, medicine, dose, time, staffId);
    }
}
