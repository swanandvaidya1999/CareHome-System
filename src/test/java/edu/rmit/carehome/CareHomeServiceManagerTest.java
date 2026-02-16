package edu.rmit.carehome;

import edu.rmit.carehome.service.CareHomeService;
import edu.rmit.carehome.exception.AuthorizationException;
import edu.rmit.carehome.exception.NotFoundException;
import edu.rmit.carehome.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class CareHomeServiceManagerTest {

    private CareHomeService service;
    private Manager manager;
    private Nurse nurse;
    private Doctor doctor;

    @BeforeEach
    void setup() {
        service = CareHomeService.getInstance();
        manager = new Manager("Boss", "admin");
        nurse = new Nurse("Nancy", "pass");
        doctor = new Doctor("Doc", "pass");

        // Manager adds staff
        service.addStaff(manager, nurse);
        service.addStaff(manager, doctor);
    }

    // --- modifyStaffPassword tests ---

    @Test
    void testManagerCanModifyPassword() {
        service.modifyStaffPassword(manager, nurse.getId(), "newPass");
        // confirm updated
        assertEquals("newPass", nurse.getPassword());
    }

    @Test
    void testNonManagerCannotModifyPassword() {
        assertThrows(AuthorizationException.class, () ->
                service.modifyStaffPassword(doctor, nurse.getId(), "hackPass")
        );
    }

    @Test
    void testModifyPasswordStaffNotFound() {
        assertThrows(NotFoundException.class, () ->
                service.modifyStaffPassword(manager, "fake-id", "whatever")
        );
    }

    // --- assignShift tests ---

    @Test
    void testManagerCanAssignShift() {
        Shift shift = new Shift(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(12, 0));
        service.assignShift(manager, nurse.getId(), shift);
        assertTrue(service.getShiftsForStaff(nurse.getId()).contains(shift));
    }

    @Test
    void testNonManagerCannotAssignShift() {
        Shift shift = new Shift(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(12, 0));
        assertThrows(AuthorizationException.class, () ->
                service.assignShift(doctor, nurse.getId(), shift)
        );
    }

    @Test
    void testAssignShiftStaffNotFound() {
        Shift shift = new Shift(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(12, 0));
        assertThrows(NotFoundException.class, () ->
                service.assignShift(manager, "fake-id", shift)
        );
    }
}
