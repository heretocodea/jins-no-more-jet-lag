import Foundation

struct Airport: Codable, Identifiable, Hashable {
    let code: String
    let city: String
    let timeZoneID: String
    var id: String { code }
    var timeZone: TimeZone { TimeZone(identifier: timeZoneID) ?? .gmt }
    var label: String { "\(city) (\(code))" }

    static let all: [Airport] = [
        .init(code: "JFK", city: "New York", timeZoneID: "America/New_York"),
        .init(code: "LHR", city: "London", timeZoneID: "Europe/London"),
        .init(code: "SFO", city: "San Francisco", timeZoneID: "America/Los_Angeles"),
        .init(code: "LAX", city: "Los Angeles", timeZoneID: "America/Los_Angeles"),
        .init(code: "CDG", city: "Paris", timeZoneID: "Europe/Paris"),
        .init(code: "HND", city: "Tokyo", timeZoneID: "Asia/Tokyo"),
        .init(code: "SIN", city: "Singapore", timeZoneID: "Asia/Singapore"),
        .init(code: "SYD", city: "Sydney", timeZoneID: "Australia/Sydney"),
        .init(code: "DXB", city: "Dubai", timeZoneID: "Asia/Dubai"),
        .init(code: "DEL", city: "New Delhi", timeZoneID: "Asia/Kolkata"),
        .init(code: "HNL", city: "Honolulu", timeZoneID: "Pacific/Honolulu"),
        .init(code: "ORD", city: "Chicago", timeZoneID: "America/Chicago")
    ]
}

struct Flight: Codable, Identifiable, Hashable {
    var id = UUID()
    var number: String
    var origin: Airport
    var destination: Airport
    var departure: Date
    var arrival: Date
    var isSample = false
    var duration: String {
        let minutes = Int(arrival.timeIntervalSince(departure) / 60)
        return "\(minutes / 60)h \(minutes % 60)m"
    }
}

struct Trip: Codable, Identifiable {
    var id = UUID()
    var flight: Flight
    var name: String
    var createdAt = Date()
}

enum Chronotype: String, Codable, CaseIterable {
    case early = "Early bird", balanced = "Balanced", late = "Night owl"
    var adjustment: Double {
        switch self { case .early: return -0.5; case .balanced: return 0; case .late: return 0.5 }
    }
}

struct Preferences: Codable {
    var bedtime: Double = 23
    var wakeTime: Double = 7
    var chronotype: Chronotype = .balanced
    var caffeine = false
    var melatonin = false
    var sleepDuration: Double {
        let duration = (wakeTime - bedtime + 24).truncatingRemainder(dividingBy: 24)
        return duration == 0 ? 8 : duration
    }
    var hasValidSleepWindow: Bool { (6...10).contains(sleepDuration) }
}

enum AdviceKind: String, Codable, CaseIterable {
    case brightLight, someLight, avoidLight, sleep, nap, optionalNap, caffeine, melatonin
    var title: String {
        switch self {
        case .brightLight: return "See bright light"
        case .someLight: return "See some light"
        case .avoidLight: return "Avoid light"
        case .sleep: return "Go to sleep"
        case .nap: return "Take a nap"
        case .optionalNap: return "Nap if you can"
        case .caffeine: return "Caffeine window"
        case .melatonin: return "Consider melatonin"
        }
    }
    var icon: String {
        switch self {
        case .brightLight: return "sun.max.fill"
        case .someLight: return "sun.haze.fill"
        case .avoidLight: return "moon.stars.fill"
        case .sleep: return "bed.double.fill"
        case .nap, .optionalNap: return "zzz"
        case .caffeine: return "cup.and.saucer.fill"
        case .melatonin: return "pills.fill"
        }
    }
    var detail: String {
        switch self {
        case .brightLight: return "Spend time outdoors in daylight. Never look directly at the sun."
        case .someLight: return "Enjoy ordinary indoor light or a gentle walk outside."
        case .avoidLight: return "Dim screens and indoor lights. Use an eye mask when resting, not when driving."
        case .sleep: return "Keep your room dark, cool, and quiet. Aim for your usual amount of sleep."
        case .nap: return "If tired, take a short 20-minute nap. Skip it if it makes nighttime sleep harder."
        case .optionalNap: return "If you need a reset, rest for up to 20 minutes. Do not force yourself to sleep."
        case .caffeine: return "If you normally use caffeine, keep it modest and stop at least 8 hours before planned sleep."
        case .melatonin: return "Optional, not a prescription. Ask a clinician or pharmacist about suitability, interactions, and timing. No dose is recommended."
        }
    }
}

struct Advice: Identifiable {
    var id: String { "\(kind.rawValue)-\(start.timeIntervalSince1970)" }
    let kind: AdviceKind
    let start: Date
    let end: Date
}

struct PlanDay: Identifiable {
    var id: Int { offset }
    let offset: Int
    let date: Date
    let timeZone: TimeZone
    let advice: [Advice]
    var phase: String {
        if offset < 0 { return "Before you fly" }
        if offset == 0 { return "Arrival day" }
        return "Settle into your rhythm"
    }
}

enum LocalTime {
    static func clock(_ date: Date, in zone: TimeZone) -> String {
        let formatter = DateFormatter()
        formatter.timeZone = zone
        formatter.dateFormat = "h:mm a"
        return formatter.string(from: date)
    }
    static func date(_ date: Date, in zone: TimeZone, format: String = "EEE, MMM d") -> String {
        let formatter = DateFormatter()
        formatter.timeZone = zone
        formatter.dateFormat = format
        return formatter.string(from: date)
    }
    static func calendar(_ zone: TimeZone) -> Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = zone
        return calendar
    }
    static func at(_ hour: Double, on day: Date, in zone: TimeZone) -> Date {
        let calendar = calendar(zone)
        let minutes = Int((hour * 60).rounded())
        let dayOffset = Int(floor(Double(minutes) / 1440))
        let minuteOfDay = ((minutes % 1440) + 1440) % 1440
        let base = calendar.date(byAdding: .day, value: dayOffset, to: calendar.startOfDay(for: day))!
        // Resolve nonexistent spring-forward times and repeated fall-back times consistently.
        return calendar.date(bySettingHour: minuteOfDay / 60, minute: minuteOfDay % 60,
                             second: 0, of: base, matchingPolicy: .nextTime,
                             repeatedTimePolicy: .first, direction: .forward)!
    }
}
