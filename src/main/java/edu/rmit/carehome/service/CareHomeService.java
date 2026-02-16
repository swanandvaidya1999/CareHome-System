package edu.rmit.carehome.service;

import edu.rmit.carehome.exception.*;
import edu.rmit.carehome.model.*;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import edu.rmit.carehome.db.Database;
import edu.rmit.carehome.db.SchemaMigrator;
import java.sql.*;

/**
 * Core service layer for the CareHome Management System.
 * Provides all business logic for managing staff, residents, wards, rooms, and shifts.
 * Supports key operations such as:
 *  - Staff management (add, authenticate, update passwords, assign shifts)
 *  - Resident management (admit, move, discharge, archive records)
 *  - Prescription and medicine administration (doctor and nurse workflows)
 *  - Compliance checking and action logging
 *  - Data persistence (save/load via serialization or database)
 *  - Automatic initialization of default data and validation rules
 * Implements Singleton pattern to ensure a single shared instance.
 * Integrates with SQLite through Database and SchemaMigrator for structured data storage.
 */

public class CareHomeService implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    //  Singleton
    private static transient volatile CareHomeService INSTANCE;

    public static CareHomeService getInstance() {
        if (INSTANCE == null) {
            synchronized (CareHomeService.class) {
                if (INSTANCE == null) {
                    INSTANCE = new CareHomeService();
                }
            }
        }
        return INSTANCE;
    }

    //  Core Data
    private final Map<String, Staff> staffById = new HashMap<>();
    private final Map<String, Resident> residentsById = new HashMap<>();
    private final Map<Integer, Room> roomsById = new HashMap<>();
    private final List<Ward> wards = new ArrayList<>();
    private final Map<String, List<Shift>> shiftsByStaffId = new HashMap<>();
    private final Map<String, List<Prescription>> prescriptionsByResidentId = new HashMap<>();
    private final Map<String, List<AdministrationRecord>> administrationsByResidentId = new HashMap<>();
    private List<ActionLog> logs = new ArrayList<>();
    private int nextResidentId = 1;

    //  Constructor
    private CareHomeService() {
        // Initialize default staff
        Manager manager = new Manager("Alice Manager", "manager123");
        Doctor doctor = new Doctor("Bob Doctor", "doctor123");
        Nurse nurse = new Nurse("Carol Nurse", "nurse123");

        staffById.put(manager.getId(), manager);
        staffById.put(doctor.getId(), doctor);
        staffById.put(nurse.getId(), nurse);

        shiftsByStaffId.put(manager.getId(), new ArrayList<>());
        shiftsByStaffId.put(doctor.getId(), new ArrayList<>());
        shiftsByStaffId.put(nurse.getId(), new ArrayList<>());

        //  Initialize wards, rooms, and beds
        initializeDefaultWards();

        //   sample resident
        Room room101 = roomsById.get(101);
        String rid = "R" + nextResidentId++;
        Resident r1 = new Resident(rid, "John Smith", Gender.MALE, 75);
        room101.admitResidentToBed(1, r1);
        residentsById.put(r1.getId(), r1);

        //  Assign default shifts to doctor & nurse
        //  Assign default shifts to doctor & nurse
        try {
            LocalDate monday = LocalDate.now().with(java.time.DayOfWeek.MONDAY);

            // Doctor: 09:00 – 10:00 (exactly 1 hour)
            Shift doctorShift = new Shift(monday, LocalTime.of(9, 0), LocalTime.of(10, 0));
            assignShift(manager, doctor.getId(), doctorShift);

            // Nurse: 14:00 – 22:00 (8 hours)
            Shift nurseShift = new Shift(monday, LocalTime.of(14, 0), LocalTime.of(22, 0));
            assignShift(manager, nurse.getId(), nurseShift);

            System.out.println(" Default shifts assigned:");
            System.out.println("  Doctor (" + doctor.getName() + "): " + doctorShift);
            System.out.println("  Nurse  (" + nurse.getName() + "): " + nurseShift);

        } catch (Exception e) {
            System.err.println(" Error assigning default shifts: " + e.getMessage());
        }


        //  Log default data
        System.out.println(" Default users loaded:");
        System.out.println("  Manager: " + manager.getId() + " / manager123");
        System.out.println("  Doctor:  " + doctor.getId() + " / doctor123");
        System.out.println("  Nurse:   " + nurse.getId() + " / nurse123");
        System.out.println("  Resident: " + r1.getName() + " (ID=" + r1.getId() + ")");
        System.out.println("✅ Wards and rooms initialized successfully");
    }

    /**
     * Initialize two default wards with multiple rooms.
     * Called automatically during service startup.
     */
    private void initializeDefaultWards() {
        Ward ward1 = new Ward("Ward 1");
        ward1.addRoom(new Room(101, 2));
        ward1.addRoom(new Room(102, 3));
        ward1.addRoom(new Room(103, 4));
        ward1.addRoom(new Room(104, 1));
        ward1.addRoom(new Room(105, 2));
        ward1.addRoom(new Room(106, 4));

        Ward ward2 = new Ward("Ward 2");
        ward2.addRoom(new Room(201, 1));
        ward2.addRoom(new Room(202, 2));
        ward2.addRoom(new Room(203, 3));
        ward2.addRoom(new Room(204, 4));
        ward2.addRoom(new Room(205, 2));
        ward2.addRoom(new Room(206, 4));

        for (Room r : ward1.getRooms()) roomsById.put(r.getNumber(), r);
        for (Room r : ward2.getRooms()) roomsById.put(r.getNumber(), r);

        wards.add(ward1);
        wards.add(ward2);

        System.out.println(" Initialized wards: " + wards.size() + " total (" +
                (ward1.getRooms().size() + ward2.getRooms().size()) + " rooms)");
    }

    // MANAGER-FRIENDLY HELPERS

    public Resident addResident(String name, Gender gender, int age,
                                int roomNumber, int bedNumber, String addedByStaffId) {
        String rid = "R" + nextResidentId++;
        Resident newResident = new Resident(rid, name, gender, age);
        // Manager instance not required here — this wraps the lower-level admit call.
        Room room = roomsById.get(roomNumber);
        if (room == null) throw new NotFoundException("Room not found: " + roomNumber);
        Bed bed = room.getBed(bedNumber);
        if (!bed.isVacant()) throw new BedOccupiedException("Bed " + bedNumber + " in Room " + roomNumber + " is already occupied");

        room.admitResidentToBed(bedNumber, newResident);
        residentsById.put(newResident.getId(), newResident);

        logAction(addedByStaffId, "Added resident " + newResident.getName() +
                " (" + newResident.getId() + ") to Room " + roomNumber + ", Bed " + bedNumber);
        return newResident;
    }

    /**
     * Discharge a resident by residentId and archive their details.
     */
    public void dischargeResident(String residentId, String byStaffId) {
        Resident resident = residentsById.get(residentId);
        if (resident == null) throw new NotFoundException("Resident not found: " + residentId);

        Bed occupiedBed = roomsById.values().stream()
                .flatMap(r -> r.getBeds().stream())
                .filter(b -> !b.isVacant() && resident.equals(b.peekResident()))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Resident not assigned to any bed."));

        archiveResidentData(resident);
        occupiedBed.removeResident();
        residentsById.remove(residentId);

        prescriptionsByResidentId.remove(residentId);
        administrationsByResidentId.remove(residentId);

        logAction(byStaffId, "Discharged resident " + resident.getName() + " (" + residentId + ")");
    }

    /**
     * Add new staff (Manager, Doctor, Nurse) by name/password/role.
     */
    public Staff addStaff(String name, String password, Role role, String addedByManagerId) {
        Staff newStaff = switch (role) {
            case DOCTOR -> new Doctor(name, password);
            case NURSE -> new Nurse(name, password);
            case MANAGER -> new Manager(name, password);
        };
        staffById.put(newStaff.getId(), newStaff);
        shiftsByStaffId.put(newStaff.getId(), new ArrayList<>());
        logAction(addedByManagerId, "Added " + role + " " + newStaff.getName() + " (" + newStaff.getId() + ")");
        return newStaff;
    }

    /**
     * Update staff password (manager UI helper).
     */
    public void updateStaffPassword(String staffId, String newPassword, String byManagerId) {
        Staff s = staffById.get(staffId);
        if (s == null) throw new NotFoundException("Staff not found: " + staffId);
        s.setPassword(newPassword);
        logAction(byManagerId, "Updated password for staff " + staffId);
    }


    //  Bootstrap Defaults

    public void ensureBootstrapDefaults() {
        boolean hasManager = staffById.values().stream()
                .anyMatch(s -> s.getRole() == Role.MANAGER);
        if (!hasManager) {
            Manager mgr = new Manager("Manager Mary", "admin123");
            staffById.put(mgr.getId(), mgr);
            shiftsByStaffId.put(mgr.getId(), new ArrayList<>());
            logAction(mgr.getId(), "System bootstrap: default manager created");
        }

        if (roomsById.isEmpty()) {
            initializeDefaultWards();
            logAction(getAnyManagerId(), "System bootstrap: default wards created");
        }
    }

    private String getAnyManagerId() {
        return staffById.values().stream()
                .filter(s -> s.getRole() == Role.MANAGER)
                .map(Staff::getId)
                .findFirst()
                .orElse("SYSTEM");
    }

    //  Authentication & Passwords
    public Staff authenticateUser(String staffId, String password) {
        Staff s = staffById.get(staffId);
        if (s == null) throw new NotFoundException("Staff not found: " + staffId);
        if (!Objects.equals(s.getPassword(), password))
            throw new AuthorizationException("Invalid credentials");
        logAction(staffId, "Authenticated");
        return s;
    }

    public boolean isRostered(Staff staff, LocalDateTime when) {
        List<Shift> shifts = shiftsByStaffId.getOrDefault(staff.getId(), List.of());
        LocalDate date = when.toLocalDate();
        LocalTime time = when.toLocalTime();

        return shifts.stream().anyMatch(s -> s.covers(date, time));
    }

    public Staff getStaffByName(String name) {
        if (name == null || name.isBlank()) return null;
        return staffById.values().stream()
                .filter(s -> s.getName().equalsIgnoreCase(name.trim()))
                .findFirst()
                .orElse(null);
    }

    public void changeOwnPassword(Staff self, String oldPassword, String newPassword) {
        if (self == null) throw new IllegalArgumentException("Staff cannot be null");
        Staff s = staffById.get(self.getId());
        if (s == null) throw new NotFoundException("Staff not found: " + self.getId());
        if (!Objects.equals(s.getPassword(), oldPassword))
            throw new AuthorizationException("Old password does not match");
        if (newPassword == null || newPassword.isBlank())
            throw new IllegalArgumentException("Password cannot be empty");
        s.setPassword(newPassword);
        logAction(self.getId(), "Changed own password");
    }


    // Staff Management

    public Staff addStaff(Staff addedBy, Staff newStaff) {
        if (!(addedBy instanceof Manager))
            throw new AuthorizationException("Only managers can add staff");
        if (staffById.containsKey(newStaff.getId()))
            throw new IllegalStateException("Staff already exists: " + newStaff.getId());
        staffById.put(newStaff.getId(), newStaff);
        shiftsByStaffId.put(newStaff.getId(), new ArrayList<>());
        logAction(addedBy.getId(), "Added staff " + newStaff.getName());
        return newStaff;
    }

    public void modifyStaffPassword(Staff modifiedBy, String staffId, String newPassword) {
        if (!(modifiedBy instanceof Manager))
            throw new AuthorizationException("Only managers can modify staff passwords");
        Staff s = staffById.get(staffId);
        if (s == null) throw new NotFoundException("Staff not found: " + staffId);
        if (newPassword == null || newPassword.isBlank())
            throw new IllegalArgumentException("Password cannot be empty");
        s.setPassword(newPassword);
        logAction(modifiedBy.getId(), "Updated password for staff ID=" + staffId);
    }

    public void assignShift(Staff assignedBy, String staffId, Shift shift) {
        if (!(assignedBy instanceof Manager))
            throw new AuthorizationException("Only managers can assign shifts");
        Staff s = staffById.get(staffId);
        if (s == null) throw new NotFoundException("Staff not found: " + staffId);

        // Nurse rule
        if (s instanceof Nurse) {
            LocalTime start = shift.getStart();
            LocalTime end = shift.getEnd();
            boolean valid = (start.equals(LocalTime.of(8, 0)) && end.equals(LocalTime.of(16, 0)))
                    || (start.equals(LocalTime.of(14, 0)) && end.equals(LocalTime.of(22, 0)));
            if (!valid)
                throw new ShiftRuleViolationException(
                        "Nurse shifts must be either 08:00–16:00 or 14:00–22:00");
        }

        // Doctor rule
        if (s instanceof Doctor && Math.abs(shift.getHours() - 1.0) > 0.01)
            throw new ShiftRuleViolationException("Doctor shifts must be exactly 1 hour");

        checkShiftRules(s, shift);
        shiftsByStaffId.get(staffId).add(shift);
        logAction(assignedBy.getId(), "Assigned shift " + shift + " to " + s.getName());
    }

    private void checkShiftRules(Staff staff, Shift newShift) {
        double hours = newShift.getHours();
        if (hours > 8.0)
            throw new ShiftRuleViolationException("Shift exceeds 8 hours: " + newShift);

        List<Shift> existing = shiftsByStaffId.getOrDefault(staff.getId(), List.of());
        for (Shift s : existing) {
            if (s.getDay().equals(newShift.getDay()) && s.overlaps(newShift)) {
                throw new ShiftRuleViolationException(
                        staff.getName() + " already has an overlapping shift on " + newShift.getDay());
            }
        }

        if (staff instanceof Nurse) {
            double totalHours = existing.stream().mapToDouble(Shift::getHours).sum() + hours;
            if (totalHours > 40)
                throw new ShiftRuleViolationException(
                        "Nurse " + staff.getName() + " exceeds 40 hours per week");
        }
    }


    //  Compliance

    public String complianceSummary() {
        StringBuilder summary = new StringBuilder();
        Map<DayOfWeek, List<String>> nurseMorningAssignments = new EnumMap<>(DayOfWeek.class);
        Map<DayOfWeek, List<String>> nurseEveningAssignments = new EnumMap<>(DayOfWeek.class);
        Map<DayOfWeek, List<String>> doctorAssignments = new EnumMap<>(DayOfWeek.class);

        // Initialize maps
        for (DayOfWeek d : DayOfWeek.values()) {
            nurseMorningAssignments.put(d, new ArrayList<>());
            nurseEveningAssignments.put(d, new ArrayList<>());
            doctorAssignments.put(d, new ArrayList<>());
        }

        // Collect assignments
        for (Map.Entry<String, List<Shift>> entry : shiftsByStaffId.entrySet()) {
            Staff staff = staffById.get(entry.getKey());
            if (staff == null) continue;

            for (Shift s : entry.getValue()) {
                DayOfWeek day = s.getDay();
                double hours = s.getHours();

                if (staff instanceof Doctor) {
                    if (Math.abs(hours - 1.0) <= 0.01)
                        doctorAssignments.get(day).add(staff.getName() + " (" + s.getStart() + "-" + s.getEnd() + ")");
                    else
                        doctorAssignments.get(day).add(staff.getName() + " invalid hours (" + hours + ")");
                } else if (staff instanceof Nurse) {
                    if (s.getStart().equals(LocalTime.of(8, 0)) && s.getEnd().equals(LocalTime.of(16, 0)))
                        nurseMorningAssignments.get(day).add(staff.getName());
                    else if (s.getStart().equals(LocalTime.of(14, 0)) && s.getEnd().equals(LocalTime.of(22, 0)))
                        nurseEveningAssignments.get(day).add(staff.getName());
                    else
                        summary.append(" Invalid nurse shift: ").append(staff.getName())
                                .append(" ").append(s).append("\n");
                }
            }
        }

        // Generate daily compliance report
        boolean allGood = true;
        for (DayOfWeek d : DayOfWeek.values()) {
            summary.append("\n=== ").append(d).append(" ===\n");

            // Doctor
            List<String> docs = doctorAssignments.get(d);
            if (docs.isEmpty()) {
                summary.append(" No 1-hour doctor shift\n");
                allGood = false;
            } else {
                summary.append(" Doctor: ").append(String.join(", ", docs)).append("\n");
            }

            // Nurse morning
            List<String> nm = nurseMorningAssignments.get(d);
            if (nm.size() == 1) {
                summary.append(" 08–16 nurse: ").append(nm.get(0)).append("\n");
            } else {
                allGood = false;
                if (nm.isEmpty())
                    summary.append(" Missing 08–16 nurse\n");
                else
                    summary.append("️ Multiple 08–16 nurses: ").append(String.join(", ", nm)).append("\n");
            }

            // Nurse evening
            List<String> ne = nurseEveningAssignments.get(d);
            if (ne.size() == 1) {
                summary.append(" 14–22 nurse: ").append(ne.get(0)).append("\n");
            } else {
                allGood = false;
                if (ne.isEmpty())
                    summary.append(" Missing 14–22 nurse\n");
                else
                    summary.append(" Multiple 14–22 nurses: ").append(String.join(", ", ne)).append("\n");
            }
        }

        if (allGood)
            return " All shifts compliant!\n" + summary;
        else
            return " Compliance issues found:\n" + summary;
    }


    //  Wards, Rooms & Residents

    public List<Ward> getAllWards() { return wards; }

    public void addWard(Ward ward) {
        if (ward == null) throw new IllegalArgumentException("Ward cannot be null");
        wards.add(ward);
        for (Room r : ward.getRooms()) roomsById.put(r.getNumber(), r);
    }

    public void addRoom(Room room) {
        if (roomsById.containsKey(room.getNumber()))
            throw new IllegalStateException("Room already exists: " + room.getNumber());
        roomsById.put(room.getNumber(), room);
    }

    public void admitResident(Manager manager, Resident resident, int roomNumber, int bedNumber) {
        if (manager.getRole() != Role.MANAGER)
            throw new AuthorizationException("Only managers can admit residents");
        if (residentsById.containsKey(resident.getId()))
            throw new IllegalStateException("Resident already admitted: " + resident.getId());

        Room room = roomsById.get(roomNumber);
        if (room == null) throw new NotFoundException("Room not found: " + roomNumber);
        if (room.isBedOccupied(bedNumber))
            throw new BedOccupiedException("Bed " + bedNumber + " already occupied");

        room.admitResidentToBed(bedNumber, resident);
        residentsById.put(resident.getId(), resident);
        logAction(manager.getId(),
                "Admitted resident " + resident.getName() +
                        " → Room " + roomNumber + " Bed " + bedNumber);
    }

    public void dischargeResident(Staff staff, int roomNumber, int bedNumber) {
        Role r = staff.getRole();
        if (!(r == Role.MANAGER || r == Role.NURSE || r == Role.DOCTOR))
            throw new AuthorizationException("Only nurse, doctor, or manager can discharge");
        Room room = roomsById.get(roomNumber);
        if (room == null) throw new NotFoundException("Room not found: " + roomNumber);
        Resident res = room.getResident(bedNumber);
        if (res == null)
            throw new BedVacantException("Bed already vacant: " + roomNumber + "/" + bedNumber);

        archiveResidentData(res);
        room.dischargeResidentFromBed(bedNumber);
        residentsById.remove(res.getId());

        prescriptionsByResidentId.remove(res.getId());
        administrationsByResidentId.remove(res.getId());

        logAction(staff.getId(),
                "Discharged " + res.getName() +
                        " from Room " + roomNumber + " Bed " + bedNumber);
    }

    public void moveResident(Nurse nurse, Bed from, Bed to) {
        if (nurse.getRole() != Role.NURSE)
            throw new AuthorizationException("Only nurses can move residents");
        if (from.isVacant())
            throw new NotFoundException("No resident in source bed");
        if (!to.isVacant())
            throw new IllegalStateException("Destination bed occupied");

        Resident movingResident = from.getResident();
        Room targetRoom = to.getRoom();

        //  Gender consistency check
        for (Bed bed : targetRoom.getBeds()) {
            if (!bed.isVacant()) {
                Resident existing = bed.getResident();
                if (existing.getGender() != movingResident.getGender()) {
                    throw new ValidationException(
                            "Cannot move resident: target room has residents of a different gender."
                    );
                }
            }
        }

        //  Perform the move
        from.removeResident();
        to.assignResident(movingResident);

        //  Log action
        logAction(
                nurse.getId(),
                String.format(
                        "Moved resident %s from Room %d Bed %d to Room %d Bed %d",
                        movingResident.getId(),
                        from.getRoomNumber(), from.getNumber(),
                        to.getRoomNumber(), to.getNumber()
                )
        );
    }


    public Resident getResidentDetails(int roomNumber, int bedNumber) {
        Room room = roomsById.get(roomNumber);
        if (room == null) throw new NotFoundException("Room not found: " + roomNumber);
        return room.getResident(bedNumber);
    }

    public String getWardStatus() {
        StringBuilder sb = new StringBuilder("Ward status:\n");
        for (Ward w : wards) {
            sb.append(w).append("\n");
            for (Room r : w.getRooms()) sb.append(r.toDetailedString()).append("\n");
        }
        return sb.toString();
    }


    //  Prescriptions & Administration

    public void addPrescription(Doctor doctor, String residentId, Prescription prescription) {
        if (doctor.getRole() != Role.DOCTOR)
            throw new AuthorizationException("Only doctors can add prescriptions");
        if (!doctor.getId().equals(prescription.getDoctorId()))
            throw new AuthorizationException("Doctor ID mismatch");
        if (!residentsById.containsKey(residentId))
            throw new NotFoundException("Resident not found: " + residentId);

        // create prescription list for resident
        List<Prescription> list = prescriptionsByResidentId
                .computeIfAbsent(residentId, k -> new ArrayList<>());

        //  Check if this doctor already has a prescription for this resident
        Optional<Prescription> existing = list.stream()
                .filter(p -> p.getDoctorId().equals(doctor.getId()))
                .findFirst();

        if (existing.isPresent()) {
            // Merge new medicines into existing prescription
            Prescription existingPres = existing.get();
            for (var entry : prescription.getSchedule().entrySet()) {
                String med = entry.getKey();
                for (var timeDose : entry.getValue().entrySet()) {
                    existingPres.addMedicine(med, timeDose.getKey(), timeDose.getValue());
                }
            }
            logAction(doctor.getId(), "Updated existing prescription for resident " + residentId);
        } else {
            list.add(prescription);
            logAction(doctor.getId(), "Added new prescription for resident " + residentId);
        }
    }


    public void administerMedicine(Staff staff, String residentId, String medicine, String dose) {
        if (!(staff instanceof Nurse))
            throw new AuthorizationException("Only nurses can administer medicine");
        administerMedicineAt((Nurse) staff, residentId, medicine, dose, LocalDateTime.now());
    }

    public void administerMedicineAt(Nurse nurse, String residentId,
                                     String medicine, String dose, LocalDateTime when) {
        if (nurse.getRole() != Role.NURSE)
            throw new AuthorizationException("Only nurses can administer medicine");
        ensureRosteredOrThrow(nurse, when);
        List<Prescription> presList = prescriptionsByResidentId.get(residentId);
        if (presList == null || presList.isEmpty())
            throw new NotFoundException("No prescription found for resident " + residentId);

        administrationsByResidentId
                .computeIfAbsent(residentId, k -> new ArrayList<>())
                .add(new AdministrationRecord(residentId, medicine, dose, when, nurse.getId()));
        logAction(nurse.getId(), "Administered " + medicine + " (" + dose + ") to resident " + residentId);
    }

    private void ensureRosteredOrThrow(Staff staff, LocalDateTime when) {
        List<Shift> shifts = shiftsByStaffId.getOrDefault(staff.getId(), List.of());
        LocalDate date = when.toLocalDate();
        LocalTime time = when.toLocalTime();

        boolean covered = shifts.stream().anyMatch(s -> s.covers(date, time));

        if (!covered) {
            throw new NotRosteredException(
                    staff.getName() + " not rostered at " + when.toString()
            );
        }
    }


    public List<Prescription> getPrescriptionsForResident(String residentId) {
        return prescriptionsByResidentId
                .computeIfAbsent(residentId, k -> new ArrayList<>()); // live list, safe to modify
    }


    public List<AdministrationRecord> getAdministrationHistory(String residentId) {
        return administrationsByResidentId.getOrDefault(residentId, List.of());
    }


    //  Logging

    public List<ActionLog> getLogs() { return logs; }

    private void logAction(String staffId, String action) {
        logs.add(new ActionLog(staffId, action));
    }


    // Archiving

    /**
     * Archives full resident details, prescriptions, and administration history to a file.
     */
    public void archiveResidentData(Resident resident) {
        if (resident == null) return;

        String rid = resident.getId();
        List<Prescription> pres = new ArrayList<>(prescriptionsByResidentId.getOrDefault(rid, List.of()));
        List<AdministrationRecord> admins = new ArrayList<>(administrationsByResidentId.getOrDefault(rid, List.of()));
        ResidentArchive archive = new ResidentArchive(resident, pres, admins, LocalDateTime.now());

        try {
            Path dir = Path.of("archive");
            if (!Files.exists(dir)) Files.createDirectories(dir);
            Path file = dir.resolve("resident_" + rid + ".dat");
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(file))) {
                out.writeObject(archive);
            }
            logAction("SYSTEM", "Archived data for resident " + rid);
        } catch (IOException e) {
            throw new RuntimeException("Failed to archive resident " + rid + ": " + e.getMessage(), e);
        }
    }

    /** Serializable record for resident archive files. */
    private static class ResidentArchive implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private final Resident resident;
        private final List<Prescription> prescriptions;
        private final List<AdministrationRecord> administrations;
        private final LocalDateTime archivedAt;

        ResidentArchive(Resident resident,
                        List<Prescription> prescriptions,
                        List<AdministrationRecord> administrations,
                        LocalDateTime archivedAt) {
            this.resident = resident;
            this.prescriptions = prescriptions;
            this.administrations = administrations;
            this.archivedAt = archivedAt;
        }

        @Override
        public String toString() {
            return "ResidentArchive{" +
                    "resident=" + resident +
                    ", prescriptions=" + prescriptions +
                    ", administrations=" + administrations +
                    ", archivedAt=" + archivedAt +
                    '}';
        }
    }


    // Helpers

    public Staff getStaff(String staffId) { return staffById.get(staffId); }

    public Resident getResidentById(String residentId) { return residentsById.get(residentId); }

    public Room getRoom(int roomNumber) {
        Room room = roomsById.get(roomNumber);
        if (room == null)
            throw new NotFoundException("Room not found: " + roomNumber);
        return room;
    }

    public Bed getBed(int roomNumber, int bedNumber) {
        Room room = getRoom(roomNumber);
        return room.getBed(bedNumber);
    }

    public Collection<Room> getAllRooms() { return roomsById.values(); }
    public Collection<Staff> getAllStaff() { return staffById.values(); }
    public Collection<Resident> getAllResidents() { return residentsById.values(); }
    /**
     * Returns a combined list of all prescriptions for all residents.
     */
    public List<Prescription> getAllPrescriptions() {
        List<Prescription> all = new ArrayList<>();
        for (List<Prescription> list : prescriptionsByResidentId.values()) {
            all.addAll(list);
        }
        return all;
    }



    public void updatePrescription(Staff staff, String residentId, Prescription updated) {
        if (!(staff instanceof Doctor))
            throw new AuthorizationException("Only doctors can update prescriptions");

        List<Prescription> list = prescriptionsByResidentId.get(residentId);
        if (list == null || list.isEmpty()) {
            addPrescription((Doctor) staff, residentId, updated);
            return;
        }

        //  Find prescription by doctor ID and replace
        boolean replaced = false;
        for (int i = 0; i < list.size(); i++) {
            Prescription existing = list.get(i);
            if (existing.getDoctorId().equals(updated.getDoctorId())) {
                list.set(i, updated);
                replaced = true;
                break;
            }
        }

        if (!replaced) list.add(updated);
        logAction(staff.getId(), "Updated prescription for resident " + residentId);
    }


    /**
     * Returns a copy of all assigned shifts grouped by staff ID.
     */
    public Map<Staff, List<Shift>> getAllShiftsByStaff() {
        Map<Staff, List<Shift>> result = new HashMap<>();
        for (Map.Entry<String, List<Shift>> entry : shiftsByStaffId.entrySet()) {
            Staff staff = getStaff(entry.getKey());
            if (staff != null) {
                result.put(staff, new ArrayList<>(entry.getValue()));
            }
        }
        return result;
    }

    public List<Shift> getShiftsForStaff(String staffId) {
        return new ArrayList<>(shiftsByStaffId.getOrDefault(staffId, List.of()));
    }


    //  Serialization (Save / Load)
    public void saveToFile(String filename) {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(filename))) {
            out.writeObject(new SaveContainer(this, logs));
            logAction("SYSTEM", "Data saved to file: " + filename);
        } catch (IOException e) {
            throw new RuntimeException("Failed to save data: " + e.getMessage(), e);
        }
    }

    public static CareHomeService loadFromFile(String filename) {
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(filename))) {
            Object obj = in.readObject();

            CareHomeService svc;
            if (obj instanceof SaveContainer container) {
                svc = container.service;
                svc.logs = container.logs != null ? container.logs : new ArrayList<>();
            } else if (obj instanceof CareHomeService oldService) {
                svc = oldService;
                svc.logs = new ArrayList<>();
            } else {
                throw new IOException("Unrecognized save format");
            }

            // Reset singleton
            INSTANCE = svc;
            svc.updateNextResidentId();
            System.out.println(" Data loaded from file: " + filename);
            return svc;
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("️ Failed to load data: " + e.getMessage());
            return null;
        }
    }

    private static class SaveContainer implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private final CareHomeService service;
        private final List<ActionLog> logs;

        SaveContainer(CareHomeService service, List<ActionLog> logs) {
            this.service = service;
            this.logs = new ArrayList<>(logs);
        }
    }

//  ROOM LOOKUP HELPERS

    public Room getRoomByNumber(int roomNumber) {
        for (Ward ward : wards) {
            for (Room room : ward.getRooms()) {
                if (room.getNumber() == roomNumber) {
                    return room;
                }
            }
        }
        throw new IllegalArgumentException("Room number " + roomNumber + " not found.");
    }


    //  Debug / Utility Methods

    public void printSystemSummary() {
        System.out.println("========== CARE HOME SUMMARY ==========");
        System.out.println("Staff count: " + staffById.size());
        System.out.println("Residents: " + residentsById.size());
        System.out.println("Rooms: " + roomsById.size());
        System.out.println("Wards: " + wards.size());
        System.out.println("Prescriptions: " + prescriptionsByResidentId.size());
        System.out.println("Administrations: " + administrationsByResidentId.size());
        System.out.println("Logs: " + logs.size());
        System.out.println("=======================================");
    }

//  ID Counter Rebuild Helper

    private void updateNextResidentId() {
        int max = residentsById.keySet().stream()
                .filter(id -> id.startsWith("R"))
                .mapToInt(id -> {
                    try { return Integer.parseInt(id.substring(1)); }
                    catch (NumberFormatException e) { return 0; }
                })
                .max().orElse(0);
        nextResidentId = max + 1;
    }

    public void clearAllData() {
        staffById.clear();
        residentsById.clear();
        roomsById.clear();
        wards.clear();
        shiftsByStaffId.clear();
        prescriptionsByResidentId.clear();
        administrationsByResidentId.clear();
        logs.clear();
        nextResidentId = 1;
    }

    public void saveToDatabase() { saveToDatabase(null); }
    public void saveToDatabase(String url) {
        try (Connection c = edu.rmit.carehome.db.Database.get(url)) {
            c.setAutoCommit(false);
            edu.rmit.carehome.db.SchemaMigrator.ensure(c);

            // wipe tables
            try (Statement s = c.createStatement()) {
                s.execute("DELETE FROM action_log");
                s.execute("DELETE FROM administration");
                s.execute("DELETE FROM prescription_item");
                s.execute("DELETE FROM prescription");
                s.execute("DELETE FROM shift");
                s.execute("DELETE FROM bed_assignment");
                s.execute("DELETE FROM resident");
                s.execute("DELETE FROM room");
                s.execute("DELETE FROM ward");
                s.execute("DELETE FROM staff");
            }

            // staff
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO staff(id,name,password,role) VALUES(?,?,?,?)")) {
                for (Staff s : getAllStaff()) {
                    ps.setString(1, s.getId());
                    ps.setString(2, s.getName());
                    ps.setString(3, s.getPassword());
                    ps.setString(4, s.getRole().name());
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            // wards
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO ward(name) VALUES(?)")) {
                for (Ward w : wards) {
                    ps.setString(1, w.getName());
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            // rooms
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO room(number, ward_name, bed_count) VALUES(?,?,?)")) {
                for (Ward w : wards) {
                    for (Room r : w.getRooms()) {
                        ps.setInt(1, r.getNumber());
                        ps.setString(2, w.getName());
                        ps.setInt(3, r.getBeds().size());
                        ps.addBatch();
                    }
                }
                ps.executeBatch();
            }

            // residents
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO resident(id,name,gender,age) VALUES(?,?,?,?)")) {
                for (Resident r : getAllResidents()) {
                    ps.setString(1, r.getId());
                    ps.setString(2, r.getName());
                    ps.setString(3, r.getGender().name());
                    ps.setInt(4, r.getAge());
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            // bed assignments
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO bed_assignment(room_number, bed_number, resident_id) VALUES(?,?,?)")) {
                for (Room room : roomsById.values()) {
                    for (Bed b : room.getBeds()) {
                        if (!b.isVacant()) {
                            ps.setInt(1, room.getNumber());
                            ps.setInt(2, b.getNumber());
                            ps.setString(3, b.peekResident().getId());
                            ps.addBatch();
                        }
                    }
                }
                ps.executeBatch();
            }

            // shifts
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO shift(staff_id, day, start, end) VALUES(?,?,?,?)")) {
                for (var e : shiftsByStaffId.entrySet()) {
                    for (Shift sh : e.getValue()) {
                        ps.setString(1, e.getKey());
                        ps.setString(2, sh.getDay().name());
                        ps.setString(3, sh.getStart().toString());
                        ps.setString(4, sh.getEnd().toString());
                        ps.addBatch();
                    }
                }
                ps.executeBatch();
            }

            // prescriptions + items
            try (PreparedStatement psPres = c.prepareStatement(
                    "INSERT INTO prescription(id,resident_id,doctor_id) VALUES(?,?,?)");
                 PreparedStatement psItem = c.prepareStatement(
                         "INSERT INTO prescription_item(prescription_id,medicine,time,dose) VALUES(?,?,?,?)")) {
                for (var e : prescriptionsByResidentId.entrySet()) {
                    String resId = e.getKey();
                    for (Prescription p : e.getValue()) {
                        int pid = Objects.hash(resId, p.getDoctorId()); // deterministic id
                        psPres.setInt(1, pid);
                        psPres.setString(2, resId);
                        psPres.setString(3, p.getDoctorId());
                        psPres.addBatch();

                        for (var medEntry : p.getSchedule().entrySet()) {
                            String med = medEntry.getKey();
                            for (var td : medEntry.getValue().entrySet()) {
                                psItem.setInt(1, pid);
                                psItem.setString(2, med);
                                psItem.setString(3, td.getKey().toString());
                                psItem.setString(4, td.getValue());
                                psItem.addBatch();
                            }
                        }
                    }
                }
                psPres.executeBatch();
                psItem.executeBatch();
            }

            // administrations
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO administration(resident_id,nurse_id,ts,medicine,dose) VALUES(?,?,?,?,?)")) {
                for (var e : administrationsByResidentId.entrySet()) {
                    for (AdministrationRecord ar : e.getValue()) {
                        ps.setString(1, ar.getResidentId());
                        ps.setString(2, ar.getStaffId());
                        ps.setString(3, ar.getTime().toString());
                        ps.setString(4, ar.getMedicine());
                        ps.setString(5, ar.getDose());
                        ps.addBatch();
                    }
                }
                ps.executeBatch();
            }

            // logs
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO action_log(ts,staff_id,action) VALUES(?,?,?)")) {
                for (ActionLog l : logs) {
                    ps.setString(1, l.getTimestamp().toString());
                    ps.setString(2, l.getStaffId());
                    ps.setString(3, l.getAction());
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            c.commit();
            logAction("SYSTEM", "Saved snapshot to DB");
        } catch (Exception ex) {
            throw new RuntimeException("DB save failed: " + ex.getMessage(), ex);
        }
    }

    public void loadFromDatabase() { loadFromDatabase(null); }

    public void loadFromDatabase(String url) {
        try (Connection c = edu.rmit.carehome.db.Database.get(url)) {
            edu.rmit.carehome.db.SchemaMigrator.ensure(c);

            clearAllData();


            // 1) STAFF
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT id,name,password,role FROM staff");
                 var rs = ps.executeQuery()) {
                while (rs.next()) {
                    Role role = Role.valueOf(rs.getString("role"));
                    Staff s = switch (role) {
                        case MANAGER -> new Manager(rs.getString("name"), rs.getString("password"));
                        case DOCTOR  -> new Doctor(rs.getString("name"), rs.getString("password"));
                        case NURSE   -> new Nurse(rs.getString("name"), rs.getString("password"));
                    };
                    // preserve stored id
                    s.setId(rs.getString("id"));
                    staffById.put(s.getId(), s);
                    // ensure shift bucket exists
                    shiftsByStaffId.put(s.getId(), new ArrayList<>());
                }
            }

            // 2) WARDS
            Map<String, Ward> wardMap = new LinkedHashMap<>();
            try (var rs = c.createStatement().executeQuery("SELECT name FROM ward")) {
                while (rs.next()) {
                    Ward w = new Ward(rs.getString("name"));
                    wards.add(w);
                    wardMap.put(w.getName(), w);
                }
            }

            // 3) ROOMS
            try (var rs = c.createStatement()
                    .executeQuery("SELECT number,ward_name,bed_count FROM room")) {
                while (rs.next()) {
                    Room r = new Room(rs.getInt("number"), rs.getInt("bed_count"));
                    roomsById.put(r.getNumber(), r);
                    Ward w = wardMap.get(rs.getString("ward_name"));
                    if (w != null) {
                        w.addRoom(r);
                    } else {
                        System.err.println("️ Room " + r.getNumber() +
                                " references missing ward '" + rs.getString("ward_name") + "'. Skipping ward link.");
                    }
                }
            }

            // 4) RESIDENTS
            try (var rs = c.createStatement()
                    .executeQuery("SELECT id,name,gender,age FROM resident")) {
                while (rs.next()) {
                    Resident r = new Resident(
                            rs.getString("id"),
                            rs.getString("name"),
                            Gender.valueOf(rs.getString("gender")),
                            rs.getInt("age"));
                    residentsById.put(r.getId(), r);
                }
            }

            // 5) BED ASSIGNMENTS
            try (var rs = c.createStatement()
                    .executeQuery("SELECT room_number,bed_number,resident_id FROM bed_assignment")) {
                while (rs.next()) {
                    int roomNo = rs.getInt("room_number");
                    int bedNo  = rs.getInt("bed_number");
                    String resId = rs.getString("resident_id");

                    Room room = roomsById.get(roomNo);
                    Resident res = residentsById.get(resId);

                    if (room == null) {
                        System.err.println("️ Skipping bed assignment: room " + roomNo + " not found.");
                        continue;
                    }
                    if (res == null) {
                        System.err.println("️ Skipping bed assignment: resident '" + resId + "' not found.");
                        continue;
                    }

                    try {
                        room.admitResidentToBed(bedNo, res);
                    } catch (Exception ex) {
                        System.err.println("️ Failed assigning resident " + resId +
                                " to room " + roomNo + " bed " + bedNo + ": " + ex.getMessage());
                    }
                }
            }

            // 6) SHIFTS
            try (var rs = c.createStatement()
                    .executeQuery("SELECT staff_id,day,start,end FROM shift")) {
                while (rs.next()) {
                    String staffId = rs.getString("staff_id");
                    Staff staff = staffById.get(staffId);
                    if (staff == null) {
                        System.err.println(" Skipping shift: staff '" + staffId + "' not found.");
                        continue;
                    }
                    DayOfWeek dow = DayOfWeek.valueOf(rs.getString("day"));
                    LocalDate anyThisWeek = LocalDate.now().with(dow);
                    LocalTime start = LocalTime.parse(rs.getString("start"));
                    LocalTime end   = LocalTime.parse(rs.getString("end"));
                    Shift sh = new Shift(anyThisWeek, start, end);
                    shiftsByStaffId.computeIfAbsent(staffId, k -> new ArrayList<>()).add(sh);
                }
            }

            // 7) PRESCRIPTIONS + ITEMS
            Map<Integer, Prescription> presById = new HashMap<>();
            try (var rs = c.createStatement()
                    .executeQuery("SELECT id,resident_id,doctor_id FROM prescription")) {
                while (rs.next()) {
                    int pid = rs.getInt("id");
                    String resId = rs.getString("resident_id");
                    String docId = rs.getString("doctor_id");

                    if (!residentsById.containsKey(resId)) {
                        System.err.println(" Skipping prescription " + pid + ": resident '" + resId + "' not found.");
                        continue;
                    }
                    if (!staffById.containsKey(docId)) {
                        System.err.println("Prescription " + pid + " references missing doctor '" + docId + "'. Will still load.");
                    }

                    Prescription p = new Prescription(docId, resId);
                    presById.put(pid, p);
                    prescriptionsByResidentId
                            .computeIfAbsent(resId, k -> new ArrayList<>())
                            .add(p);
                }
            }

            try (var rs = c.createStatement()
                    .executeQuery("SELECT prescription_id,medicine,time,dose FROM prescription_item")) {
                while (rs.next()) {
                    int pid = rs.getInt("prescription_id");
                    Prescription p = presById.get(pid);
                    if (p == null) {
                        System.err.println("⚠️ Skipping prescription_item for missing prescription id " + pid);
                        continue;
                    }
                    p.addMedicine(
                            rs.getString("medicine"),
                            LocalTime.parse(rs.getString("time")),
                            rs.getString("dose"));
                }
            }

            // 8) ADMINISTRATIONS
            try (var rs = c.createStatement()
                    .executeQuery("SELECT resident_id,nurse_id,ts,medicine,dose FROM administration")) {
                while (rs.next()) {
                    String resId = rs.getString("resident_id");
                    String nurseId = rs.getString("nurse_id");

                    if (!residentsById.containsKey(resId)) {
                        System.err.println("️ Skipping administration: resident '" + resId + "' not found.");
                        continue;
                    }
                    if (!staffById.containsKey(nurseId)) {
                        System.err.println(" Skipping administration for resident '" + resId +
                                "': nurse '" + nurseId + "' not found.");
                        continue;
                    }

                    administrationsByResidentId
                            .computeIfAbsent(resId, k -> new ArrayList<>())
                            .add(new AdministrationRecord(
                                    resId,
                                    rs.getString("medicine"),
                                    rs.getString("dose"),
                                    LocalDateTime.parse(rs.getString("ts")),
                                    nurseId));
                }
            }

            // 9) LOGS
            try (var rs = c.createStatement()
                    .executeQuery("SELECT ts,staff_id,action FROM action_log")) {
                while (rs.next()) {
                    logs.add(new ActionLog(
                            rs.getString("staff_id"),
                            rs.getString("action"),
                            LocalDateTime.parse(rs.getString("ts"))));
                }
            }

            // Rebuild counters
            updateNextResidentId();


            logAction("SYSTEM", "Loaded snapshot from DB");
        } catch (Exception ex) {
            throw new RuntimeException("DB load failed: " + ex.getMessage(), ex);
        }
    }
}