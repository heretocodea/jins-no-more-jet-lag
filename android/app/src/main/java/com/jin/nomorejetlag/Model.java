package com.jin.nomorejetlag;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class Model {
    private Model() {}

    public static final class Airport {
        public final String code, city;
        public final ZoneId zone;
        public Airport(String code, String city, String zone) {
            this.code = code;
            this.city = city;
            this.zone = ZoneId.of(zone);
        }
        @Override public String toString() { return city + " (" + code + ")"; }
    }
    public static final List<Airport> AIRPORTS = Collections.unmodifiableList(Arrays.asList(
        new Airport("JFK", "New York", "America/New_York"),
        new Airport("LHR", "London", "Europe/London"),
        new Airport("SFO", "San Francisco", "America/Los_Angeles"),
        new Airport("LAX", "Los Angeles", "America/Los_Angeles"),
        new Airport("CDG", "Paris", "Europe/Paris"),
        new Airport("HND", "Tokyo", "Asia/Tokyo"),
        new Airport("SIN", "Singapore", "Asia/Singapore"),
        new Airport("SYD", "Sydney", "Australia/Sydney"),
        new Airport("DXB", "Dubai", "Asia/Dubai"),
        new Airport("DEL", "New Delhi", "Asia/Kolkata"),
        new Airport("HNL", "Honolulu", "Pacific/Honolulu"),
        new Airport("ORD", "Chicago", "America/Chicago")
    ));
    public static Airport airport(String code) {
        for (Airport airport : AIRPORTS) if (airport.code.equals(code)) return airport;
        throw new IllegalArgumentException("Unknown airport: " + code);
    }

    public static final class Flight {
        public final String number;
        public final Airport origin, destination;
        public final Instant departure, arrival;
        public final boolean sample;
        public Flight(String number, Airport origin, Airport destination, Instant departure,
                      Instant arrival, boolean sample) {
            if (origin.code.equals(destination.code)) throw new IllegalArgumentException("Choose different airports.");
            long duration = Duration.between(departure, arrival).getSeconds();
            if (duration <= 0 || duration > 36 * 3600) {
                throw new IllegalArgumentException("Arrival must be after departure, with a flight duration of 36 hours or less. Check both local dates.");
            }
            if (number.trim().isEmpty()) throw new IllegalArgumentException("Enter your flight number.");
            this.number = number.trim();
            this.origin = origin;
            this.destination = destination;
            this.departure = departure;
            this.arrival = arrival;
            this.sample = sample;
        }
        public String duration() {
            long minutes = Duration.between(departure, arrival).toMinutes();
            return (minutes / 60) + "h " + (minutes % 60) + "m";
        }
    }
    public static final class Trip {
        public final String id, name;
        public final Flight flight;
        public Trip(String name, Flight flight) { this(UUID.randomUUID().toString(), name, flight); }
        public Trip(String id, String name, Flight flight) {
            this.id = id;
            this.name = name.trim().isEmpty() ? flight.destination.city + " getaway" : name.trim();
            this.flight = flight;
        }
    }
    public static final class Preferences {
        public int bedtime = 23 * 60, wakeTime = 7 * 60, chronotype = 0;
        public boolean caffeine = false, melatonin = false;
        public int sleepMinutes() { return Math.floorMod(wakeTime - bedtime, 1440); }
        public boolean valid() {
            return bedtime >= 0 && bedtime < 1440 && wakeTime >= 0 && wakeTime < 1440
                && sleepMinutes() >= 360 && sleepMinutes() <= 600 && chronotype >= -1 && chronotype <= 1;
        }
    }
    public enum Kind {
        BRIGHT_LIGHT("See bright light", "Spend time outdoors in daylight. Never look directly at the sun."),
        SOME_LIGHT("See some light", "Enjoy ordinary indoor light or a gentle walk outside."),
        AVOID_LIGHT("Avoid light", "Dim screens and indoor lights. Use an eye mask when resting, never when driving."),
        SLEEP("Go to sleep", "Keep your room dark, cool, and quiet. Aim for your usual amount of sleep."),
        NAP("Take a nap", "If tired, take a short 20-minute nap. Skip it if it makes nighttime sleep harder."),
        OPTIONAL_NAP("Nap if you can", "Rest for up to 20 minutes if you need a reset. Do not force yourself to sleep."),
        CAFFEINE("Caffeine window", "If you normally use caffeine, keep it modest and stop at least 8 hours before planned sleep."),
        MELATONIN("Consider melatonin", "Optional, not a prescription. Ask a clinician or pharmacist about suitability, interactions, and timing. No dose is recommended.");
        public final String title, detail;
        Kind(String title, String detail) { this.title = title; this.detail = detail; }
    }
    public static final class Advice {
        public final Kind kind;
        public final Instant start, end;
        public Advice(Kind kind, Instant start, Instant end) {
            this.kind = kind; this.start = start; this.end = end;
        }
        public String id() { return kind.name() + ":" + start.toEpochMilli(); }
    }
    public static final class PlanDay {
        public final int offset;
        public final LocalDate date;
        public final ZoneId zone;
        public final List<Advice> advice;
        public PlanDay(int offset, LocalDate date, ZoneId zone, List<Advice> advice) {
            this.offset = offset; this.date = date; this.zone = zone; this.advice = advice;
        }
        public String phase() { return offset < 0 ? "Before you fly" : offset == 0 ? "Arrival day" : "Settle into your rhythm"; }
    }
}
