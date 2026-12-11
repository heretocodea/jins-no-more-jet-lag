package com.jin.nomorejetlag;

import org.junit.Test;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static com.jin.nomorejetlag.Model.*;
import static org.junit.Assert.*;

public final class PlannerTest {
    private Trip trip(String from, String to, String departure) {
        Instant start = Instant.parse(departure);
        return new Trip("Test trip", new Flight("TEST 1", airport(from), airport(to), start, start.plusSeconds(7 * 3600), false));
    }
    private Trip trip() { return trip("JFK", "LHR", "2027-01-15T21:00:00Z"); }
    @Test public void eastWestOffsets() {
        assertEquals(5, Planner.shift(trip().flight), 0);
        assertEquals(-5, Planner.shift(trip("LHR", "JFK", "2027-01-15T21:00:00Z").flight), 0);
    }
    @Test public void dateLineShortestDirection() {
        assertEquals(-7, Planner.shift(trip("SFO", "HND", "2027-01-15T21:00:00Z").flight), 0);
    }
    @Test public void fractionalOffset() {
        assertEquals(5.5, Planner.shift(trip("LHR", "DEL", "2027-01-15T21:00:00Z").flight), 0);
    }
    @Test public void differentDstTransitionDates() {
        assertEquals(4, Planner.shift(trip("JFK", "LHR", "2027-03-15T21:00:00Z").flight), 0);
    }
    @Test public void localDatesAndZones() {
        List<PlanDay> days = Planner.days(trip(), new Preferences());
        assertEquals(8, days.size());
        assertEquals(LocalDate.of(2027, 1, 13), days.get(0).date);
        assertEquals(LocalDate.of(2027, 1, 16), days.get(2).date);
        assertEquals(ZoneId.of("America/New_York"), days.get(0).zone);
        assertEquals(ZoneId.of("Europe/London"), days.get(2).zone);
        for (int i = 0; i < days.size(); i++) assertEquals(i - 2, days.get(i).offset);
    }
    @Test public void allRequiredAdviceCategories() {
        Set<Kind> kinds = new HashSet<>();
        for (PlanDay day : Planner.days(trip(), new Preferences())) for (Advice advice : day.advice) kinds.add(advice.kind);
        for (Kind kind : new Kind[]{Kind.BRIGHT_LIGHT, Kind.SOME_LIGHT, Kind.AVOID_LIGHT, Kind.SLEEP, Kind.NAP, Kind.OPTIONAL_NAP}) assertTrue(kinds.contains(kind));
        assertFalse(kinds.contains(Kind.CAFFEINE));
        assertFalse(kinds.contains(Kind.MELATONIN));
    }
    @Test public void independentAdviceToggles() {
        for (boolean caffeine : new boolean[]{false, true}) for (boolean melatonin : new boolean[]{false, true}) {
            Preferences prefs = new Preferences();
            prefs.caffeine = caffeine; prefs.melatonin = melatonin;
            Set<Kind> kinds = new HashSet<>();
            for (PlanDay day : Planner.days(trip(), prefs)) for (Advice advice : day.advice) kinds.add(advice.kind);
            assertEquals(caffeine, kinds.contains(Kind.CAFFEINE));
            assertEquals(melatonin, kinds.contains(Kind.MELATONIN));
        }
    }
    @Test public void everyAirportPairHasValidWindows() {
        for (Airport from : AIRPORTS) for (Airport to : AIRPORTS) if (from != to) {
            for (PlanDay day : Planner.days(trip(from.code, to.code, "2027-01-15T21:00:00Z"), new Preferences())) {
                Set<Kind> kinds = new HashSet<>();
                Set<String> ids = new HashSet<>();
                for (Advice advice : day.advice) {
                    assertTrue(advice.end.isAfter(advice.start));
                    assertEquals(day.date, advice.start.atZone(day.zone).toLocalDate());
                    assertTrue(ids.add(advice.id()));
                    kinds.add(advice.kind);
                }
                assertTrue(kinds.contains(Kind.SLEEP));
                assertTrue(kinds.contains(Kind.BRIGHT_LIGHT));
                assertTrue(kinds.contains(Kind.AVOID_LIGHT));
            }
        }
    }
    @Test public void overnightSleepIsVisible() {
        PlanDay day = Planner.days(trip("JFK", "ORD", "2027-01-15T21:00:00Z"), new Preferences()).get(7);
        int count = 0;
        for (Advice advice : day.advice) if (advice.kind == Kind.SLEEP) {
            count++;
            if (advice.start.atZone(day.zone).getHour() == 23) assertEquals(8 * 3600, Duration.between(advice.start, advice.end).getSeconds());
        }
        assertEquals(2, count);
    }
    @Test public void daytimeSleepWorks() {
        Preferences prefs = new Preferences();
        prefs.bedtime = 9 * 60; prefs.wakeTime = 17 * 60;
        for (PlanDay day : Planner.days(trip(), prefs)) {
            assertTrue(day.advice.stream().anyMatch(advice -> advice.kind == Kind.SLEEP));
            assertTrue(day.advice.stream().anyMatch(advice -> advice.kind == Kind.BRIGHT_LIGHT));
        }
    }
    @Test public void chronotypeShiftsByAnHour() {
        Preferences early = new Preferences(), late = new Preferences();
        early.chronotype = -1; late.chronotype = 1;
        Instant a = lastSleep(Planner.days(trip(), early).get(7));
        Instant b = lastSleep(Planner.days(trip(), late).get(7));
        assertEquals(3600, Duration.between(a, b).getSeconds());
    }
    private Instant lastSleep(PlanDay day) {
        Instant sleep = null;
        for (Advice advice : day.advice) if (advice.kind == Kind.SLEEP) sleep = advice.start;
        return sleep;
    }
    @Test public void caffeineEndsEightHoursBeforeNextSleep() {
        Preferences prefs = new Preferences();
        prefs.caffeine = true;
        List<PlanDay> days = Planner.days(trip(), prefs);
        for (PlanDay day : days) for (Advice coffee : day.advice) if (coffee.kind == Kind.CAFFEINE) {
            Instant next = null;
            for (PlanDay other : days) for (Advice sleep : other.advice) {
                if (sleep.kind == Kind.SLEEP && sleep.start.isAfter(coffee.start) && (next == null || sleep.start.isBefore(next))) next = sleep.start;
            }
            if (next != null) assertTrue(Duration.between(coffee.end, next).getSeconds() >= 8 * 3600);
        }
    }
    @Test public void sleepWindowValidation() {
        Preferences prefs = new Preferences();
        assertTrue(prefs.valid());
        prefs.bedtime = prefs.wakeTime;
        assertFalse(prefs.valid());
        prefs.bedtime = 4 * 60;
        assertFalse(prefs.valid());
        prefs.bedtime = 21 * 60;
        assertTrue(prefs.valid());
    }
    @Test public void sampleSearchAndUnknownNumber() {
        Airport from = airport("JFK"), to = airport("LHR");
        LocalDate day = LocalDate.of(2027, 1, 15);
        assertEquals(3, Planner.search(from, to, day, "").size());
        assertEquals(1, Planner.search(from, to, day, "db 101").size());
        assertEquals(0, Planner.search(from, to, day, "ZZ 999").size());
        assertEquals(0, Planner.search(from, from, day, "").size());
        assertTrue(Planner.search(from, to, day, "").stream().allMatch(flight -> flight.sample));
    }
    @Test public void manualFlightValidation() {
        Instant start = Instant.parse("2027-01-15T12:00:00Z");
        assertThrows(IllegalArgumentException.class, () -> new Flight("", airport("JFK"), airport("LHR"), start, start.plusSeconds(3600), false));
        assertThrows(IllegalArgumentException.class, () -> new Flight("TEST", airport("JFK"), airport("JFK"), start, start.plusSeconds(3600), false));
        assertThrows(IllegalArgumentException.class, () -> new Flight("TEST", airport("JFK"), airport("LHR"), start, start.minusSeconds(3600), false));
        assertThrows(IllegalArgumentException.class, () -> new Flight("TEST", airport("JFK"), airport("LHR"), start, start.plusSeconds(37 * 3600), false));
    }
    @Test public void daylightSavingGapAndRepeat() {
        ZoneId zone = airport("JFK").zone;
        LocalDateTime gap = LocalDateTime.of(2027, 3, 14, 2, 30);
        assertThrows(IllegalArgumentException.class, () -> Planner.ticketTime(gap, zone));
        assertEquals(3, Planner.at(150, gap.toLocalDate(), zone).atZone(zone).getHour());
        assertEquals(Instant.parse("2027-11-07T05:30:00Z"), Planner.ticketTime(LocalDateTime.of(2027, 11, 7, 1, 30), zone));
    }
    @Test public void defaultTripName() {
        assertEquals("London getaway", new Trip(" ", trip().flight).name);
    }
}
