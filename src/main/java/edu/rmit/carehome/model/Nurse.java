package edu.rmit.carehome.model;

public class Nurse extends Staff {
    public Nurse(String name, String password) {
        super(name, password, Role.NURSE);
    }
}
