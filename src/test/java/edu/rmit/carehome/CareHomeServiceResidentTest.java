package edu.rmit.carehome;

import edu.rmit.carehome.exception.*;
import edu.rmit.carehome.model.*;
import edu.rmit.carehome.service.CareHomeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CareHomeServiceResidentTest {

    private CareHomeService service;
    private Manager manager;
    private Resident alice;

    @BeforeEach
    void setup() {
        service = CareHomeService.getInstance();
        manager = new Manager("Boss", "admin");
        alice = new Resident("Alice", Gender.FEMALE, 75);

        // Add a room with 2 beds for testing (int, not String)
        service.addRoom(new Room(101, 2));
    }

    @Test
    void testAdmitResident() {
        service.admitResident(manager, alice, 101, 1);
        assertTrue(service.getWardStatus().contains("Alice"));
    }

    @Test
    void testAdmitResidentBedOccupied() {
        service.admitResident(manager, alice, 101, 1);
        Resident bob = new Resident("Bob", Gender.MALE, 80);
        assertThrows(BedOccupiedException.class, () ->
                service.admitResident(manager, bob, 101, 1));
    }

    @Test
    void testDischargeResident() {
        service.admitResident(manager, alice, 101, 1);
        service.dischargeResident(manager, 101, 1);
        assertTrue(service.getWardStatus().contains("vacant"));
    }

    @Test
    void testDischargeFromVacantBed() {
        assertThrows(BedVacantException.class, () ->
                service.dischargeResident(manager, 101, 1));
    }
}
