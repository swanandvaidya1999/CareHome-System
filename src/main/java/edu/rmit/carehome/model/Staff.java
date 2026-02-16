package edu.rmit.carehome.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collection;
import java.util.Objects;

/**
 * Abstract base class for staff members (Manager, Doctor, Nurse).
 */
public abstract class Staff implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    //  Static counters for generating IDs
    private static int doctorCounter  = 1;
    private static int nurseCounter   = 1;
    private static int managerCounter = 1;

    private static final Object COUNTER_LOCK = new Object();

    //  Instance fields
    // NOTE: `id` is no longer final to allow assignment from database
    private String id;
    private String name;
    private String password;
    private Role role;

    //  CONSTRUCTORS

    /**
     * Standard constructor  generates a new ID automatically.
     */
    protected Staff(String name, String password, Role role) {
        validateInputs(name, password, role);

        this.name = name.trim();
        this.password = password;
        this.role = role;
        this.id = generateId(role);
    }

    /**
     * Constructor used when loading from database.
     */
    protected Staff(String id, String name, String password, Role role, boolean fromDb) {
        validateInputs(name, password, role);
        if (id == null || id.isBlank())
            throw new IllegalArgumentException("Staff ID cannot be empty");

        this.id = id.trim();
        this.name = name.trim();
        this.password = password;
        this.role = role;
    }

    //  VALIDATION & ID HANDLING

    private static void validateInputs(String name, String password, Role role) {
        if (name == null || name.isBlank())
            throw new IllegalArgumentException("Staff name cannot be empty");
        if (password == null || password.isBlank())
            throw new IllegalArgumentException("Password cannot be empty");
        if (role == null)
            throw new IllegalArgumentException("Staff role cannot be null");
    }

    private static String generateId(Role role) {
        synchronized (COUNTER_LOCK) {
            return switch (role) {
                case DOCTOR  -> "D" + (doctorCounter++);
                case NURSE   -> "N" + (nurseCounter++);
                case MANAGER -> "M" + (managerCounter++);
            };
        }
    }

    /**
     * Recomputes counters after loading all staff from DB or serialized data.
     */
    public static void recomputeCountersFrom(Collection<Staff> staff) {
        int maxD = 0, maxN = 0, maxM = 0;

        if (staff != null) {
            for (Staff s : staff) {
                if (s == null || s.id == null || s.id.length() < 2) continue;
                char prefix = Character.toUpperCase(s.id.charAt(0));
                int suffix = parseSuffix(s.id);
                switch (prefix) {
                    case 'D' -> maxD = Math.max(maxD, suffix);
                    case 'N' -> maxN = Math.max(maxN, suffix);
                    case 'M' -> maxM = Math.max(maxM, suffix);
                }
            }
        }

        synchronized (COUNTER_LOCK) {
            doctorCounter  = Math.max(1, maxD + 1);
            nurseCounter   = Math.max(1, maxN + 1);
            managerCounter = Math.max(1, maxM + 1);
        }
    }

    private static int parseSuffix(String id) {
        try {
            return Integer.parseInt(id.substring(1));
        } catch (Exception e) {
            return 0;
        }
    }



    public String getId() { return id; }
    public String getName() { return name; }
    public String getPassword() { return password; }
    public Role getRole() { return role; }

    public void setPassword(String newPassword) {
        if (newPassword == null || newPassword.isBlank()) {
            throw new IllegalArgumentException("Password cannot be empty");
        }
        this.password = newPassword;
    }

    /**
     * Allows assigning ID when loading from database.
     * This replaces old `setIdForLoad()` calls.
     */
    public void setId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Staff ID cannot be null or blank");
        }
        this.id = id.trim();
    }

    public void setName(String name) {
        if (name == null || name.isBlank())
            throw new IllegalArgumentException("Name cannot be blank");
        this.name = name.trim();
    }

    public void setRole(Role role) {
        if (role == null)
            throw new IllegalArgumentException("Role cannot be null");
        this.role = role;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Staff staff)) return false;
        return Objects.equals(id, staff.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return role + " {id='" + id + "', name='" + name + "'}";
    }
}
