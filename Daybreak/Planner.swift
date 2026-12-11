import Foundation

enum Planner {
    static func shift(for flight: Flight) -> Double {
        let difference = Double(flight.destination.timeZone.secondsFromGMT(for: flight.arrival)
            - flight.origin.timeZone.secondsFromGMT(for: flight.arrival)) / 3600
        // Use the shorter circadian direction for routes crossing the date line.
        if difference > 12 { return difference - 24 }
        if difference < -12 { return difference + 24 }
        return difference
    }

    static func days(for trip: Trip, preferences: Preferences) -> [PlanDay] {
        let flight = trip.flight
        let shift = shift(for: flight)
        let direction = shift >= 0 ? -1.0 : 1.0
        let preAdjustment = min(abs(shift), 2)
        return (-2...5).map { offset in
            let zone = offset < 0 ? flight.origin.timeZone : flight.destination.timeZone
            let anchor = offset < 0 ? flight.departure : flight.arrival
            let calendar = LocalTime.calendar(zone)
            let day = calendar.date(byAdding: .day, value: offset,
                                    to: calendar.startOfDay(for: anchor))!
            let remaining = max(0, abs(shift) - preAdjustment - Double(max(0, offset)))
            let bedtime: Double
            if offset < 0 {
                bedtime = preferences.bedtime + direction * min(abs(shift), Double(offset + 3))
            } else {
                bedtime = preferences.bedtime - direction * remaining
            }
            let sleepHour = (bedtime + preferences.chronotype.adjustment + 48)
                .truncatingRemainder(dividingBy: 24)
            let wakeHour = (sleepHour + preferences.sleepDuration).truncatingRemainder(dividingBy: 24)
            var entries: [Advice] = []
            func add(_ kind: AdviceKind, _ start: Date, _ hours: Double) {
                entries.append(Advice(kind: kind, start: start, end: start.addingTimeInterval(hours * 3600)))
            }
            // Adjacent cycles preserve overnight windows, including routines that sleep during the day.
            for cycle in -1...1 {
                let cycleDay = calendar.date(byAdding: .day, value: cycle, to: day)!
                let sleep = LocalTime.at(sleepHour, on: cycleDay, in: zone)
                let wake = LocalTime.at(wakeHour, on: cycleDay, in: zone)
                // These are routine-building windows, not a clinical phase-response model.
                if abs(shift) < 0.5 || shift > 0 {
                    add(.brightLight, wake, 2)
                    add(.someLight, wake.addingTimeInterval(2 * 3600), 4)
                } else {
                    add(.someLight, wake, 4)
                    add(.brightLight, sleep.addingTimeInterval(-5 * 3600), 2)
                }
                add(.avoidLight, sleep.addingTimeInterval(-2 * 3600), 2)
                add(.sleep, sleep, preferences.sleepDuration)
                add(offset == 0 ? .nap : .optionalNap, wake.addingTimeInterval(6 * 3600), 1.0 / 3)
                if preferences.caffeine {
                    let nextSleep = sleep > wake ? sleep :
                        LocalTime.at(sleepHour, on: calendar.date(byAdding: .day, value: 1, to: cycleDay)!, in: zone)
                    let end = min(wake.addingTimeInterval(3 * 3600), nextSleep.addingTimeInterval(-8 * 3600))
                    if end > wake { add(.caffeine, wake, end.timeIntervalSince(wake) / 3600) }
                }
                if preferences.melatonin {
                    add(.melatonin, sleep.addingTimeInterval(-3600), 0.5)
                }
            }
            // Keep every card on its labeled local date; overnight sleep can end the next morning.
            let start = calendar.startOfDay(for: day)
            let end = calendar.date(byAdding: .day, value: 1, to: start)!
            entries = entries.filter { $0.end > start && $0.start < end }.map {
                Advice(kind: $0.kind, start: max($0.start, start), end: $0.end)
            }
            return PlanDay(offset: offset, date: day, timeZone: zone,
                           advice: entries.sorted { $0.start == $1.start ? $0.kind.rawValue < $1.kind.rawValue : $0.start < $1.start })
        }
    }
}

enum SampleFlights {
    static func search(origin: Airport, destination: Airport, date: Date, query: String) -> [Flight] {
        guard origin != destination else { return [] }
        let durations: [String: Double] = ["JFK-LHR": 7, "LHR-JFK": 8, "SFO-HND": 11.5,
                                          "HND-SFO": 9.5, "LAX-SYD": 15, "SYD-LAX": 13.5]
        let hours = durations["\(origin.code)-\(destination.code)"]
            ?? max(3, abs(Double(destination.timeZone.secondsFromGMT(for: date)
                - origin.timeZone.secondsFromGMT(for: date))) / 3600 + 3)
        return [9.0, 14.5, 21.0].enumerated().map { index, hour in
            let departure = LocalTime.at(hour, on: date, in: origin.timeZone)
            return Flight(number: "DB \(100 + index)", origin: origin, destination: destination,
                          departure: departure, arrival: departure.addingTimeInterval(hours * 3600), isSample: true)
        }.filter { query.isEmpty || $0.number.localizedCaseInsensitiveContains(query) }
    }
}
