import SwiftUI

enum Theme {
    static let background = Color(red: 0.99, green: 0.97, blue: 0.95)
    static let card = Color(red: 1.0, green: 0.99, blue: 0.98)
    static let accent = Color(red: 0.43, green: 0.24, blue: 0.68)
    static let onAccent = Color.white
    static let text = Color(red: 0.19, green: 0.14, blue: 0.24)
    static let muted = Color(red: 0.43, green: 0.38, blue: 0.46)
    static let amber = Color(red: 0.59, green: 0.32, blue: 0.07)
    static let terracotta = Color(red: 0.61, green: 0.29, blue: 0.18)
    static let rose = Color(red: 0.60, green: 0.25, blue: 0.36)
    static let lavender = Color(red: 0.94, green: 0.90, blue: 0.98)
    static let peach = Color(red: 0.99, green: 0.89, blue: 0.82)
    static let blush = Color(red: 0.99, green: 0.90, blue: 0.92)
}

extension AdviceKind {
    var color: Color {
        switch self {
        case .brightLight, .someLight: return Theme.amber
        case .avoidLight, .sleep, .nap, .optionalNap: return Theme.accent
        case .caffeine: return Theme.terracotta
        case .melatonin: return Theme.rose
        }
    }
    var surface: Color {
        switch self {
        case .brightLight, .someLight, .caffeine: return Theme.peach
        case .avoidLight, .sleep, .nap, .optionalNap: return Theme.lavender
        case .melatonin: return Theme.blush
        }
    }
}

struct Eyebrow: View {
    let text: String
    var body: some View {
        Text(text.uppercased()).font(.system(size: 11, weight: .bold, design: .monospaced))
            .tracking(2).foregroundStyle(Theme.muted)
    }
}

struct PrimaryButton: View {
    let title: String
    let icon: String
    let action: () -> Void
    var body: some View {
        Button(action: action) {
            Label(title, systemImage: icon)
                .font(.headline).frame(maxWidth: .infinity).padding(18)
                .foregroundStyle(Theme.onAccent).background(Theme.accent, in: RoundedRectangle(cornerRadius: 18))
        }
        .buttonStyle(.plain)
    }
}

struct FlightSummary: View {
    let flight: Flight
    var body: some View {
        VStack(alignment: .leading, spacing: 18) {
            HStack {
                Eyebrow(text: flight.isSample ? "Sample itinerary" : flight.number)
                Spacer()
                Text(flight.duration).font(.caption).foregroundStyle(Theme.muted)
            }
            HStack(alignment: .center) {
                airport(flight.origin, date: flight.departure)
                Spacer()
                VStack(spacing: 6) {
                    Image(systemName: "airplane").foregroundStyle(Theme.accent)
                    Rectangle().fill(Theme.muted.opacity(0.3)).frame(width: 45, height: 1)
                }
                Spacer()
                airport(flight.destination, date: flight.arrival)
            }
            HStack {
                Text(LocalTime.date(flight.departure, in: flight.origin.timeZone))
                Spacer()
                Text(LocalTime.date(flight.arrival, in: flight.destination.timeZone))
            }.font(.caption).foregroundStyle(Theme.muted)
        }
        .foregroundStyle(Theme.text)
        .padding(20).background(Theme.card, in: RoundedRectangle(cornerRadius: 24))
    }
    private func airport(_ airport: Airport, date: Date) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(airport.code).font(.system(size: 32, weight: .semibold, design: .rounded))
            Text(airport.city).font(.caption).foregroundStyle(Theme.muted)
            Text(LocalTime.clock(date, in: airport.timeZone)).font(.subheadline.weight(.medium))
        }
    }
}

struct SafetyNote: View {
    var body: some View {
        Label("General wellness guidance, not medical advice. Your plan is an estimate, not a clinically validated treatment. Never sacrifice safety to follow a schedule.", systemImage: "info.circle")
            .font(.caption).foregroundStyle(Theme.muted).fixedSize(horizontal: false, vertical: true)
    }
}
