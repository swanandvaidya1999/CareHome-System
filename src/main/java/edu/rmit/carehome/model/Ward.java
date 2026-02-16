package edu.rmit.carehome.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a ward in the care home, which contains multiple rooms.
 */
public class Ward {

    // Fields
    private final String name;          // e.g. "1", "2", or "A"
    private final List<Room> rooms = new ArrayList<>();

    //  Constructor
    public Ward(String name) {
        this.name = name;
    }

    //  Core Methods
    public void addRoom(Room room) {
        rooms.add(room);
    }

    public List<Room> getRooms() {
        return rooms;
    }


    public String getName() {
        return name;
    }

    public int getNumber() {
        try {
            return Integer.parseInt(name);
        } catch (NumberFormatException e) {
            return 0; // fallback if name isn't numeric
        }
    }

    @Override
    public String toString() {
        return "Ward " + name + " with " + rooms.size() + " rooms";
    }
}
