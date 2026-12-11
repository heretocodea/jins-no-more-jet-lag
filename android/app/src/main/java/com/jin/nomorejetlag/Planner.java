package com.jin.nomorejetlag;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import static com.jin.nomorejetlag.Model.*;

public final class Planner {
    private Planner() {}
    public static double shift(Flight flight) {
        double hours = (flight.destination.zone.getRules().getOffset(flight.arrival).getTotalSeconds()
            - flight.origin.zone.getRules().getOffset(flight.arrival).getTotalSeconds()) / 3600.0;
        if (hours > 12) return hours - 24;
        if (hours < -12) return hours + 24;
        return hours;
    }
    public static Instant at(int minutes, LocalDate date, ZoneId zone) {
        // Java's zone resolver moves nonexistent DST times forward and chooses the earlier repeated offset.
        return date.plusDays(Math.floorDiv(minutes, 1440))
            .atTime(LocalTime.of(Math.floorMod(minutes, 1440) / 60, Math.floorMod(minutes, 60)))
            .atZone(zone).toInstant();
    }
    public static Instant ticketTime(LocalDateTime time, ZoneId zone) {
        if (zone.getRules().getValidOffsets(time).isEmpty()) {
            throw new IllegalArgumentException("This local time does not exist because of daylight saving time. Check your ticket.");
        }
        return time.atZone(zone).toInstant();
    }
    public static List<PlanDay> days(Trip trip, Preferences preferences) {
        if (!preferences.valid()) throw new IllegalArgumentException("Choose a sleep window of 6–10 hours.");
        List<PlanDay> days = new ArrayList<>();
        double shift = shift(trip.flight);
        int direction = shift >= 0 ? -1 : 1;
        for (int offset = -2; offset <= 5; offset++) {
            ZoneId zone = offset < 0 ? trip.flight.origin.zone : trip.flight.destination.zone;
            Instant anchor = offset < 0 ? trip.flight.departure : trip.flight.arrival;
            LocalDate date = anchor.atZone(zone).toLocalDate().plusDays(offset);
            double remaining = Math.max(0, Math.abs(shift) - Math.min(Math.abs(shift), 2) - Math.max(0, offset));
            int bedtime = (int) Math.round(preferences.bedtime + (offset < 0
                ? direction * Math.min(Math.abs(shift), offset + 3) * 60 : -direction * remaining * 60));
            int sleepMinutes = Math.floorMod(bedtime + preferences.chronotype * 30, 1440);
            int wakeMinutes = (sleepMinutes + preferences.sleepMinutes()) % 1440;
            List<Advice> entries = new ArrayList<>();
            // Adjacent cycles keep carry-over sleep and daytime sleep routines visible.
            for (int cycle = -1; cycle <= 1; cycle++) {
                LocalDate cycleDate = date.plusDays(cycle);
                Instant sleep = at(sleepMinutes, cycleDate, zone);
                Instant wake = at(wakeMinutes, cycleDate, zone);
                if (Math.abs(shift) < 0.5 || shift > 0) {
                    add(entries, Kind.BRIGHT_LIGHT, wake, 120);
                    add(entries, Kind.SOME_LIGHT, wake.plusSeconds(7200), 240);
                } else {
                    add(entries, Kind.SOME_LIGHT, wake, 240);
                    add(entries, Kind.BRIGHT_LIGHT, sleep.minusSeconds(5 * 3600), 120);
                }
                add(entries, Kind.AVOID_LIGHT, sleep.minusSeconds(7200), 120);
                add(entries, Kind.SLEEP, sleep, preferences.sleepMinutes());
                add(entries, offset == 0 ? Kind.NAP : Kind.OPTIONAL_NAP, wake.plusSeconds(6 * 3600), 20);
                if (preferences.caffeine) {
                    Instant nextSleep = sleep.isAfter(wake) ? sleep : at(sleepMinutes, cycleDate.plusDays(1), zone);
                    Instant cutoff = nextSleep.minusSeconds(8 * 3600);
                    Instant end = wake.plusSeconds(3 * 3600).isBefore(cutoff) ? wake.plusSeconds(3 * 3600) : cutoff;
                    if (end.isAfter(wake)) entries.add(new Advice(Kind.CAFFEINE, wake, end));
                }
                if (preferences.melatonin) add(entries, Kind.MELATONIN, sleep.minusSeconds(3600), 30);
            }
            Instant start = date.atStartOfDay(zone).toInstant();
            Instant end = date.plusDays(1).atStartOfDay(zone).toInstant();
            List<Advice> visible = new ArrayList<>();
            for (Advice advice : entries) {
                if (advice.end.isAfter(start) && advice.start.isBefore(end)) {
                    visible.add(new Advice(advice.kind, advice.start.isBefore(start) ? start : advice.start, advice.end));
                }
            }
            visible.sort(Comparator.comparing((Advice advice) -> advice.start).thenComparing(advice -> advice.kind.name()));
            days.add(new PlanDay(offset, date, zone, visible));
        }
        return days;
    }
    private static void add(List<Advice> entries, Kind kind, Instant start, int minutes) {
        entries.add(new Advice(kind, start, start.plusSeconds(minutes * 60L)));
    }
    public static List<Flight> search(Airport from, Airport to, LocalDate date, String query) {
        List<Flight> flights = new ArrayList<>();
        if (from.code.equals(to.code)) return flights;
        double hours;
        switch (from.code + "-" + to.code) {
            case "JFK-LHR": hours = 7; break;
            case "LHR-JFK": hours = 8; break;
            case "SFO-HND": hours = 11.5; break;
            case "HND-SFO": hours = 9.5; break;
            case "LAX-SYD": hours = 15; break;
            case "SYD-LAX": hours = 13.5; break;
            default:
                Instant instant = date.atStartOfDay(from.zone).toInstant();
                hours = Math.max(3, Math.abs(to.zone.getRules().getOffset(instant).getTotalSeconds()
                    - from.zone.getRules().getOffset(instant).getTotalSeconds()) / 3600.0 + 3);
        }
        int[] times = {540, 870, 1260};
        for (int i = 0; i < times.length; i++) {
            String number = "DB " + (100 + i);
            if (!number.toLowerCase(Locale.ROOT).contains(query.trim().toLowerCase(Locale.ROOT))) continue;
            Instant departure = at(times[i], date, from.zone);
            flights.add(new Flight(number, from, to, departure, departure.plusSeconds((long) (hours * 3600)), true));
        }
        return flights;
    }
}
