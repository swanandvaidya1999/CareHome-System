package edu.rmit.carehome.model;

public class Doctor extends Staff {
    public Doctor(String name, String password) {
        super(name, password, Role.DOCTOR);
    }
}
