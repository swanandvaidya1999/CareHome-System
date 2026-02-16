package edu.rmit.carehome.model;

import java.io.Serial;
import java.io.Serializable;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Represents a staff shift with a specific calendar date, start time, and end time.
 */
public class Shift implements Serializable {

    @Serial
    private static final long serialVersionUID = 2L;

    private final LocalDate date;   // full date (e.g. 2025-10-11)
    private final DayOfWeek day;    // derived from date
    private final LocalTime start;
    private final LocalTime end;

    /**
     * Create a Shift from a specific date and start/end times.
     */
    public Shift(LocalDate date, LocalTime start, LocalTime end) {
        if (date == null)
            throw new IllegalArgumentException("Shift date cannot be null");
        if (start == null || end == null)
            throw new IllegalArgumentException("Start and end times cannot be null");
        if (!end.isAfter(start))
            throw new IllegalArgumentException("Shift end must be after start");

        this.date = date;
        this.day = date.getDayOfWeek();
        this.start = start;
        this.end = end;

        if (getHours() > 8) {
            throw new IllegalArgumentException("Shift cannot exceed 8 hours");
        }
    }


    public Shift(DayOfWeek day, LocalTime start, LocalTime end) {
        this(findNextDate(day), start, end);
    }

    public LocalDate getDate() {
        return date;
    }

    public DayOfWeek getDay() {
        return day;
    }

    public LocalTime getStart() {
        return start;
    }

    public LocalTime getEnd() {
        return end;
    }

    /** Returns total hours in this shift */
    public double getHours() {
        long minutes = Duration.between(start, end).toMinutes();
        return minutes / 60.0;
    }

    /** Checks whether this shift covers a given time on the same date. */
    public boolean covers(LocalDate checkDate, LocalTime checkTime) {
        return this.date.equals(checkDate)
                && !checkTime.isBefore(start)
                && checkTime.isBefore(end);
    }

    /** Checks overlap with another shift (same staff, same date). */
    public boolean overlaps(Shift other) {
        if (!this.date.equals(other.date)) return false;
        return this.start.isBefore(other.end) && other.start.isBefore(this.end);
    }

    private static LocalDate findNextDate(DayOfWeek day) {
        LocalDate today = LocalDate.now();
        return today.with(java.time.temporal.TemporalAdjusters.nextOrSame(day));
    }

    @Override
    public String toString() {
        DateTimeFormatter df = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter tf = DateTimeFormatter.ofPattern("HH:mm");
        return "Shift{" +
                "date=" + date.format(df) +
                ", day=" + day +
                ", start=" + start.format(tf) +
                ", end=" + end.format(tf) +
                ", hours=" + String.format("%.1f", getHours()) +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Shift shift)) return false;
        return Objects.equals(date, shift.date) &&
                Objects.equals(start, shift.start) &&
                Objects.equals(end, shift.end);
    }

    @Override
    public int hashCode() {
        return Objects.hash(date, start, end);
    }
}
