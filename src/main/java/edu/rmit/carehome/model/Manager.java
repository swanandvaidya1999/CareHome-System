package edu.rmit.carehome.model;

public class Manager extends Staff {
    public Manager(String name, String password) {
        super(name, password, Role.MANAGER);
    }
}
