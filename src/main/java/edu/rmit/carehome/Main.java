package edu.rmit.carehome;

import edu.rmit.carehome.model.*;
import edu.rmit.carehome.service.CareHomeService;

import java.time.DayOfWeek;
import java.time.LocalTime;

/**
 * Demonstration entry point for CareHome system backend (non-GUI).
 * Uses Singleton CareHomeService, automatic staff/ward setup, and sample actions.
 */
public class Main {
    private static final String SAVE_FILE = "carehome.ser";

    public static void main(String[] args) {

        //  Load existing system or create new singleton instance ---
        CareHomeService service = CareHomeService.loadFromFile(SAVE_FILE);
        if (service == null) {
            service = CareHomeService.getInstance();
            System.out.println("Starting new CareHome instance...");
        } else {
            System.out.println("Loaded existing CareHome instance.");
        }

        //  Ensure default manager exists
        Manager mgr = (Manager) service.getStaff("M1");
        if (mgr == null) {
            mgr = new Manager("Sarah", "admin123");
            service.addStaff(mgr, mgr);
            System.out.println("Default manager created: " + mgr.getName());
        }

        //  Add staff if not present
        Doctor doc = (Doctor) service.getStaffByName("Dr. Smith");
        if (doc == null) {
            doc = new Doctor("Dr. Smith", "docpass");
            service.addStaff(mgr, doc);
        }

        Nurse nurse = (Nurse) service.getStaffByName("Nurse Kelly");
        if (nurse == null) {
            nurse = new Nurse("Nurse Kelly", "nursepass");
            service.addStaff(mgr, nurse);
        }

        //  Setup rooms / ward
        if (service.getAllRooms().isEmpty()) {
            Ward ward1 = new Ward("Ward 1");
            Room room101 = new Room(101, 2);
            ward1.addRoom(room101);
            service.addRoom(room101);
            System.out.println("Created default ward and room.");
        }

        //  Admit a resident
        Room room101 = service.getRoom(101);
        Bed bed1 = room101.findVacantBed();
        if (bed1 == null) {
            System.out.println("No vacant bed available!");
            return;
        }

        Resident alice = new Resident("Alice", Gender.FEMALE, 75);
        service.admitResident(mgr, alice, 101, bed1.getNumber());
        System.out.println("Resident admitted: " + alice.getName());

        //  Doctor prescribes medicine
        Prescription pres = new Prescription(doc.getId(), alice.getId());
        pres.addMedicine("Paracetamol", LocalTime.of(10, 0), "500mg");
        pres.addMedicine("Paracetamol", LocalTime.of(18, 0), "500mg");
        service.addPrescription(doc, alice.getId(), pres);
        System.out.println("Prescription added by doctor.");

        //  Nurse administers one dose
        service.administerMedicine(nurse, alice.getId(), "Paracetamol", "500mg");
        System.out.println("Nurse administered medication.");

        //  Assign a shift to staff for compliance tracking
        service.assignShift(mgr, doc.getId(), new Shift(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0)));
        service.assignShift(mgr, nurse.getId(), new Shift(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0)));

        // Save system state
        service.saveToFile(SAVE_FILE);

        //  Display logs for audit
        System.out.println("\n=== Action Logs ===");
        service.getLogs().forEach(System.out::println);

        System.out.println("\n=== Compliance Summary ===");
        System.out.println(service.complianceSummary());

        System.out.println("\nSystem state saved to " + SAVE_FILE);
    }
}
