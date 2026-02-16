package edu.rmit.carehome.model;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Represents one logged action in the system.
 */
public class ActionLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final LocalDateTime timestamp;
    private final String staffId;
    private final String action;


    public ActionLog(String staffId, String action) {
        this(staffId, action, LocalDateTime.now());
    }


    public ActionLog(String staffId, String action, LocalDateTime timestamp) {
        if (staffId == null || staffId.isBlank()) {
            throw new IllegalArgumentException("Staff ID cannot be null or blank");
        }
        if (action == null || action.isBlank()) {
            throw new IllegalArgumentException("Action description cannot be null or blank");
        }
        this.staffId = staffId.trim();
        this.action = action.trim();
        this.timestamp = (timestamp != null) ? timestamp : LocalDateTime.now();
    }

    // ==== Getters ====
    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getStaffId() {
        return staffId;
    }

    public String getAction() {
        return action;
    }

    //  String Representation
    @Override
    public String toString() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return "[" + timestamp.format(fmt) + "] staff=" + staffId + " action=" + action;
    }

    //  Equality & Hashing
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ActionLog that)) return false;
        return Objects.equals(timestamp, that.timestamp) &&
                Objects.equals(staffId, that.staffId) &&
                Objects.equals(action, that.action);
    }

    @Override
    public int hashCode() {
        return Objects.hash(timestamp, staffId, action);
    }
}
