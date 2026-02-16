package edu.rmit.carehome.db;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public final class SchemaMigrator {
    private SchemaMigrator() {}

    public static void ensure(Connection c) throws SQLException {
        try (Statement s = c.createStatement()) {
            // Core
            s.execute("""
            CREATE TABLE IF NOT EXISTS staff(
              id TEXT PRIMARY KEY,
              name TEXT NOT NULL,
              password TEXT NOT NULL,
              role TEXT NOT NULL
            )""");

            s.execute("""
            CREATE TABLE IF NOT EXISTS ward(
              name TEXT PRIMARY KEY
            )""");

            s.execute("""
            CREATE TABLE IF NOT EXISTS room(
              number INTEGER PRIMARY KEY,
              ward_name TEXT NOT NULL REFERENCES ward(name),
              bed_count INTEGER NOT NULL
            )""");

            s.execute("""
            CREATE TABLE IF NOT EXISTS resident(
              id TEXT PRIMARY KEY,
              name TEXT NOT NULL,
              gender TEXT NOT NULL,
              age INTEGER NOT NULL
            )""");

            s.execute("""
            CREATE TABLE IF NOT EXISTS bed_assignment(
              room_number INTEGER NOT NULL REFERENCES room(number),
              bed_number  INTEGER NOT NULL,
              resident_id TEXT NOT NULL REFERENCES resident(id),
              PRIMARY KEY(room_number, bed_number)
            )""");

            s.execute("""
            CREATE TABLE IF NOT EXISTS shift(
              staff_id TEXT NOT NULL REFERENCES staff(id),
              day TEXT NOT NULL,           -- MONDAY..SUNDAY
              start TEXT NOT NULL,         -- HH:MM
              end   TEXT NOT NULL,
              PRIMARY KEY(staff_id, day, start)
            )""");

            s.execute("""
            CREATE TABLE IF NOT EXISTS prescription(
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              resident_id TEXT NOT NULL REFERENCES resident(id),
              doctor_id   TEXT NOT NULL REFERENCES staff(id)
            )""");

            s.execute("""
            CREATE TABLE IF NOT EXISTS prescription_item(
              prescription_id INTEGER NOT NULL REFERENCES prescription(id),
              medicine TEXT NOT NULL,
              time     TEXT NOT NULL,   -- HH:MM
              dose     TEXT NOT NULL
            )""");

            s.execute("""
            CREATE TABLE IF NOT EXISTS administration(
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              resident_id TEXT NOT NULL REFERENCES resident(id),
              nurse_id    TEXT NOT NULL REFERENCES staff(id),
              ts          TEXT NOT NULL, -- ISO-8601
              medicine    TEXT NOT NULL,
              dose        TEXT NOT NULL
            )""");

            s.execute("""
            CREATE TABLE IF NOT EXISTS action_log(
              ts TEXT NOT NULL,     -- ISO-8601
              staff_id TEXT NOT NULL,
              action   TEXT NOT NULL
            )""");
        }
    }
}
