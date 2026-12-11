import XCTest
@testable import Daybreak

final class DaybreakTests: XCTestCase {
    private func airport(_ code: String) -> Airport { Airport.all.first { $0.code == code }! }
    private func trip(_ from: String = "JFK", _ to: String = "LHR",
                      departure: String = "2027-01-15T21:00:00Z", hours: Double = 7) -> Trip {
        let date = ISO8601DateFormatter().date(from: departure)!
        return Trip(flight: Flight(number: "TEST 1", origin: airport(from), destination: airport(to),
                                  departure: date, arrival: date.addingTimeInterval(hours * 3600)),
                    name: "Test journey")
    }

    func testEastAndWestTimeShift() {
        XCTAssertEqual(Planner.shift(for: trip().flight), 5)
        XCTAssertEqual(Planner.shift(for: trip("LHR", "JFK").flight), -5)
    }
    func testDateLineUsesShorterDirection() {
        XCTAssertEqual(Planner.shift(for: trip("SFO", "HND", hours: 11).flight), -7)
    }
    func testHalfHourZone() {
        XCTAssertEqual(Planner.shift(for: trip("LHR", "DEL").flight), 5.5)
    }
    func testDifferentDSTTransitionDates() {
        XCTAssertEqual(Planner.shift(for: trip(departure: "2027-03-15T21:00:00Z").flight), 4)
    }
    func testPlanDatesAndZones() {
        let journey = trip()
        let days = Planner.days(for: journey, preferences: Preferences())
        XCTAssertEqual(days.map(\.offset), Array(-2...5))
        XCTAssertEqual(days[0].timeZone.identifier, "America/New_York")
        XCTAssertEqual(days[2].timeZone.identifier, "Europe/London")
        XCTAssertEqual(LocalTime.date(days[0].date, in: days[0].timeZone, format: "yyyy-MM-dd"), "2027-01-13")
        XCTAssertEqual(LocalTime.date(days[2].date, in: days[2].timeZone, format: "yyyy-MM-dd"), "2027-01-16")
    }
    func testEveryLightAndSleepOptionIsPresent() {
        let kinds = Set(Planner.days(for: trip(), preferences: Preferences()).flatMap(\.advice).map(\.kind))
        for kind in [AdviceKind.brightLight, .someLight, .avoidLight, .sleep, .nap, .optionalNap] {
            XCTAssertTrue(kinds.contains(kind), "\(kind)")
        }
        XCTAssertFalse(kinds.contains(.caffeine))
        XCTAssertFalse(kinds.contains(.melatonin))
    }
    func testAdviceTogglesAreIndependent() {
        for caffeine in [false, true] {
            for melatonin in [false, true] {
                var preferences = Preferences()
                preferences.caffeine = caffeine
                preferences.melatonin = melatonin
                let kinds = Set(Planner.days(for: trip(), preferences: preferences).flatMap(\.advice).map(\.kind))
                XCTAssertEqual(kinds.contains(.caffeine), caffeine)
                XCTAssertEqual(kinds.contains(.melatonin), melatonin)
            }
        }
    }
    func testAllRoutesHaveValidLocalWindows() {
        for origin in Airport.all {
            for destination in Airport.all where origin != destination {
                var journey = trip()
                journey.flight.origin = origin
                journey.flight.destination = destination
                let days = Planner.days(for: journey, preferences: Preferences())
                for day in days {
                    XCTAssertTrue(day.advice.contains { $0.kind == .sleep })
                    XCTAssertTrue(day.advice.contains { $0.kind == .brightLight })
                    XCTAssertTrue(day.advice.contains { $0.kind == .avoidLight })
                    XCTAssertEqual(Set(day.advice.map(\.id)).count, day.advice.count)
                    for advice in day.advice {
                        XCTAssertGreaterThan(advice.end, advice.start)
                        XCTAssertTrue(LocalTime.calendar(day.timeZone).isDate(advice.start, inSameDayAs: day.date))
                    }
                }
            }
        }
    }
    func testOvernightSleepIsNotLost() {
        let days = Planner.days(for: trip("JFK", "ORD"), preferences: Preferences())
        let day = days[7]
        let sleeps = day.advice.filter { $0.kind == .sleep }
        XCTAssertEqual(sleeps.count, 2)
        XCTAssertEqual(LocalTime.calendar(day.timeZone).component(.hour, from: sleeps[0].start), 0)
        XCTAssertEqual(LocalTime.calendar(day.timeZone).component(.hour, from: sleeps[1].start), 23)
        XCTAssertEqual(sleeps[1].end.timeIntervalSince(sleeps[1].start), 8 * 3600)
    }
    func testCaffeineCutoffProtectsSleep() {
        var preferences = Preferences()
        preferences.caffeine = true
        let advice = Planner.days(for: trip(), preferences: preferences).flatMap(\.advice)
        for caffeine in advice where caffeine.kind == .caffeine {
            let nextSleep = advice.filter { $0.kind == .sleep && $0.start > caffeine.start }
                .min { $0.start < $1.start }
            if let nextSleep {
                XCTAssertGreaterThanOrEqual(nextSleep.start.timeIntervalSince(caffeine.end), 8 * 3600)
            }
        }
    }
    func testChronotypeChangesSchedule() {
        var early = Preferences()
        early.chronotype = .early
        var late = Preferences()
        late.chronotype = .late
        let earlySleep = Planner.days(for: trip(), preferences: early)[7].advice.last { $0.kind == .sleep }!
        let lateSleep = Planner.days(for: trip(), preferences: late)[7].advice.last { $0.kind == .sleep }!
        XCTAssertEqual(lateSleep.start.timeIntervalSince(earlySleep.start), 3600)
    }
    func testDaytimeSleepRoutine() {
        var preferences = Preferences()
        preferences.bedtime = 9
        preferences.wakeTime = 17
        let days = Planner.days(for: trip(), preferences: preferences)
        XCTAssertTrue(days.allSatisfy { $0.advice.contains { $0.kind == .sleep } })
        XCTAssertTrue(days.allSatisfy { $0.advice.contains { $0.kind == .brightLight } })
    }
    func testSleepWindowValidation() {
        var preferences = Preferences()
        XCTAssertEqual(preferences.sleepDuration, 8)
        XCTAssertTrue(preferences.hasValidSleepWindow)
        preferences.bedtime = 4
        XCTAssertFalse(preferences.hasValidSleepWindow)
        preferences.bedtime = 21
        XCTAssertTrue(preferences.hasValidSleepWindow)
    }
    func testSpringForwardProducesValidIntervals() {
        let journey = trip("LHR", "JFK", departure: "2027-03-14T01:00:00Z")
        let days = Planner.days(for: journey, preferences: Preferences())
        for advice in days.flatMap(\.advice) { XCTAssertGreaterThan(advice.end, advice.start) }
        let date = ISO8601DateFormatter().date(from: "2027-03-14T12:00:00Z")!
        let missingHour = LocalTime.at(2.5, on: date, in: airport("JFK").timeZone)
        XCTAssertEqual(LocalTime.calendar(airport("JFK").timeZone).component(.hour, from: missingHour), 3)
    }
    func testSampleSearchAndFiltering() {
        let date = ISO8601DateFormatter().date(from: "2027-01-15T12:00:00Z")!
        let results = SampleFlights.search(origin: airport("JFK"), destination: airport("LHR"), date: date, query: "")
        XCTAssertEqual(results.count, 3)
        XCTAssertTrue(results.allSatisfy { $0.isSample && $0.arrival > $0.departure })
        XCTAssertEqual(SampleFlights.search(origin: airport("JFK"), destination: airport("LHR"), date: date, query: "db 101").count, 1)
        XCTAssertTrue(SampleFlights.search(origin: airport("JFK"), destination: airport("LHR"), date: date, query: "ZZ 999").isEmpty)
        XCTAssertTrue(SampleFlights.search(origin: airport("JFK"), destination: airport("JFK"), date: date, query: "").isEmpty)
    }
    @MainActor func testTripPersistenceAndDeletion() {
        let suite = "DaybreakTests.\(UUID().uuidString)"
        let defaults = UserDefaults(suiteName: suite)!
        defer { defaults.removePersistentDomain(forName: suite) }
        let store = TripStore(defaults: defaults)
        XCTAssertTrue(store.trips.isEmpty)
        let journey = trip()
        store.add(journey)
        store.preferences.melatonin = true
        let restored = TripStore(defaults: defaults)
        XCTAssertEqual(restored.selectedTrip?.id, journey.id)
        XCTAssertTrue(restored.preferences.melatonin)
        restored.delete(journey.id)
        XCTAssertTrue(TripStore(defaults: defaults).trips.isEmpty)
        XCTAssertNil(restored.selectedTrip)
    }
    @MainActor func testCorruptStorageIsReportedAndRetained() {
        let suite = "DaybreakTests.\(UUID().uuidString)"
        let defaults = UserDefaults(suiteName: suite)!
        defer { defaults.removePersistentDomain(forName: suite) }
        let data = Data("not-json".utf8)
        defaults.set(data, forKey: "daybreak.state.v1")
        let store = TripStore(defaults: defaults)
        XCTAssertNotNil(store.storageWarning)
        XCTAssertEqual(defaults.data(forKey: "daybreak.state.v1"), data)
    }
}
