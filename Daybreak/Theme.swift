import SwiftUI

enum Theme {
    static let background = Color(red: 0.035, green: 0.075, blue: 0.095)
    static let card = Color(red: 0.075, green: 0.13, blue: 0.15)
    static let lime = Color(red: 0.82, green: 0.96, blue: 0.49)
    static let muted = Color(red: 0.65, green: 0.73, blue: 0.73)
    static let blue = Color(red: 0.54, green: 0.72, blue: 0.98)
}

extension AdviceKind {
    var color: Color {
        switch self {
        case .brightLight, .someLight: return Theme.lime
        case .avoidLight, .sleep, .nap, .optionalNap: return Theme.blue
        case .caffeine, .melatonin: return Color(red: 0.94, green: 0.73, blue: 0.56)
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
                .foregroundStyle(Theme.background).background(Theme.lime, in: RoundedRectangle(cornerRadius: 18))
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
                    Image(systemName: "airplane").foregroundStyle(Theme.lime)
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
