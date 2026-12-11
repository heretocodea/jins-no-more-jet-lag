import SwiftUI

@MainActor
struct RootView: View {
    @EnvironmentObject private var store: TripStore
    @State private var tab = 0
    @State private var addingTrip = false
    var body: some View {
        TabView(selection: $tab) {
            NavigationStack { PlanView(addingTrip: $addingTrip) }
                .tabItem { Label("My plan", systemImage: "sun.horizon.fill") }.tag(0)
            NavigationStack { TripsView(addingTrip: $addingTrip, selectedTab: $tab) }
                .tabItem { Label("Trips", systemImage: "airplane") }.tag(1)
            NavigationStack { PreferencesView() }
                .tabItem { Label("You", systemImage: "person.crop.circle") }.tag(2)
        }
        .sheet(isPresented: $addingTrip) { AddTripView { tab = 0 } }
        .alert("Storage notice", isPresented: Binding(
            get: { store.storageWarning != nil }, set: { if !$0 { store.storageWarning = nil } }
        )) { Button("OK") { store.storageWarning = nil } } message: {
            Text(store.storageWarning ?? "")
        }
    }
}

@MainActor
struct PlanView: View {
    @EnvironmentObject private var store: TripStore
    @Binding var addingTrip: Bool
    @State private var selectedDay = 0
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 24) {
                HStack {
                    Label("Jin's No-more-jet-lag", systemImage: "sun.horizon.fill")
                        .font(.system(size: 20, weight: .semibold, design: .rounded)).foregroundStyle(Theme.accent)
                        .fixedSize(horizontal: false, vertical: true)
                    Spacer()
                    Button { addingTrip = true } label: {
                        Image(systemName: "plus").font(.title3).padding(12)
                            .background(Theme.card, in: Circle())
                    }.accessibilityLabel("Add trip")
                }
                if let trip = store.selectedTrip {
                    plan(trip)
                } else {
                    welcome
                }
            }.padding(22)
        }
        .foregroundStyle(Theme.text)
        .background(Theme.background).toolbar(.hidden, for: .navigationBar)
        .onChange(of: store.selectedTrip?.id) { _, _ in selectedDay = 0 }
    }

    private var welcome: some View {
        VStack(alignment: .leading, spacing: 28) {
            Eyebrow(text: "A better landing starts here")
            Text("New time zone.\nSame you.")
                .font(.system(size: 48, weight: .medium, design: .rounded)).tracking(-2)
            Text("Find your rhythm before you arrive. A little light, a little rest, a more thoughtful journey.")
                .font(.title3).foregroundStyle(Theme.muted)
            ZStack {
                Circle().stroke(Theme.accent.opacity(0.12), lineWidth: 1).frame(width: 240, height: 240)
                Circle().stroke(Theme.accent.opacity(0.2), lineWidth: 1).frame(width: 185, height: 185)
                Circle().fill(Theme.peach).frame(width: 112, height: 112)
                    .shadow(color: Theme.rose.opacity(0.12), radius: 40)
                Image(systemName: "airplane").font(.system(size: 36)).rotationEffect(.degrees(-30))
                    .foregroundStyle(Theme.accent)
            }.frame(maxWidth: .infinity).padding(.vertical, 12).accessibilityHidden(true)
            PrimaryButton(title: "Plan your first trip", icon: "arrow.up.right") { addingTrip = true }
            HStack(alignment: .top, spacing: 18) {
                feature("sun.max", "Find the light")
                feature("moon", "Rest smarter")
                feature("globe", "Arrive ready")
            }
            SafetyNote()
        }
    }
    private func feature(_ icon: String, _ title: String) -> some View {
        VStack(spacing: 10) {
            Image(systemName: icon).foregroundStyle(Theme.accent)
            Text(title).font(.caption).foregroundStyle(Theme.muted)
        }.frame(maxWidth: .infinity)
    }

    @ViewBuilder private func plan(_ trip: Trip) -> some View {
        let days = Planner.days(for: trip, preferences: store.preferences)
        let day = days.first { $0.offset == selectedDay } ?? days[2]
        let shift = Planner.shift(for: trip.flight)
        VStack(alignment: .leading, spacing: 8) {
            Eyebrow(text: "YOUR PERSONAL RHYTHM")
            Text("Hello, \(trip.flight.destination.city).")
                .font(.system(size: 36, weight: .medium, design: .rounded)).tracking(-1)
            Text("Let’s make the time change feel smaller.")
                .foregroundStyle(Theme.muted)
        }
        if store.trips.count > 1 {
            Menu {
                ForEach(store.trips) { item in
                    Button(item.name) { store.selectedTripID = item.id }
                }
            } label: {
                Label(trip.name, systemImage: "chevron.down").font(.subheadline).foregroundStyle(Theme.accent)
            }
        }
        FlightSummary(flight: trip.flight)
        HStack(spacing: 10) {
            Image(systemName: "globe.europe.africa.fill").foregroundStyle(Theme.accent)
            Text(abs(shift) < 0.5 ? "No time shift. Keep your routine." :
                 "\(abs(shift).formatted(.number.precision(.fractionLength(0...1))))h \(shift >= 0 ? "eastward" : "westward") shift · one day at a time")
                .font(.caption).foregroundStyle(Theme.muted)
        }
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 10) {
                ForEach(days) { item in
                    Button { withAnimation(.easeInOut(duration: 0.2)) { selectedDay = item.offset } } label: {
                        VStack(spacing: 6) {
                            Text(item.offset < 0 ? "PRE \(abs(item.offset))" : item.offset == 0 ? "ARRIVE" : "DAY \(item.offset)")
                                .font(.system(size: 10, weight: .bold, design: .monospaced))
                            Text(LocalTime.date(item.date, in: item.timeZone, format: "d"))
                                .font(.title2.weight(.semibold))
                            Text(LocalTime.date(item.date, in: item.timeZone, format: "EEE")).font(.caption2)
                        }
                        .frame(width: 66).padding(.vertical, 14)
                        .foregroundStyle(selectedDay == item.offset ? Theme.onAccent : Theme.muted)
                        .background(selectedDay == item.offset ? Theme.accent : Theme.card, in: RoundedRectangle(cornerRadius: 18))
                    }.buttonStyle(.plain)
                        .accessibilityLabel("\(item.phase), \(LocalTime.date(item.date, in: item.timeZone))")
                        .accessibilityAddTraits(selectedDay == item.offset ? .isSelected : [])
                }
            }
        }
        VStack(alignment: .leading, spacing: 6) {
            HStack {
                Text(day.phase).font(.title3.weight(.semibold))
                Spacer()
                Text("\(day.advice.count) steps").font(.caption).foregroundStyle(Theme.muted)
            }
            Text("All times in \(day.offset < 0 ? trip.flight.origin.city : trip.flight.destination.city) · \(day.timeZone.identifier)")
                .font(.caption).foregroundStyle(Theme.muted)
        }
        if day.offset == 0 {
            Label("Travel comes first. Follow airline instructions, and skip steps that conflict with your flight or safe travel.", systemImage: "airplane")
                .font(.caption).foregroundStyle(Theme.muted)
                .padding(16).background(Theme.peach, in: RoundedRectangle(cornerRadius: 16))
        }
        VStack(spacing: 12) {
            ForEach(day.advice) { advice in AdviceCard(advice: advice, timeZone: day.timeZone) }
        }
        HStack(spacing: 8) {
            Image(systemName: "slider.horizontal.3").foregroundStyle(Theme.accent)
            Text("Made for your sleep rhythm. Fine-tune it in You.")
                .font(.caption).foregroundStyle(Theme.muted)
        }
        SafetyNote()
    }
}

struct AdviceCard: View {
    let advice: Advice
    let timeZone: TimeZone
    @State private var expanded = false
    var body: some View {
        Button { withAnimation { expanded.toggle() } } label: {
            HStack(alignment: .top, spacing: 14) {
                Image(systemName: advice.kind.icon).font(.title3)
                    .foregroundStyle(advice.kind.color).frame(width: 44, height: 44)
                    .background(advice.kind.surface, in: RoundedRectangle(cornerRadius: 14))
                VStack(alignment: .leading, spacing: 7) {
                    Text(timeRange).font(.system(size: 11, weight: .medium, design: .monospaced))
                        .foregroundStyle(Theme.muted)
                    Text(advice.kind.title).font(.headline).foregroundStyle(Theme.text)
                    if expanded {
                        Text(advice.kind.detail).font(.subheadline).foregroundStyle(Theme.muted)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
                Spacer(minLength: 0)
                Image(systemName: expanded ? "chevron.up" : "chevron.down")
                    .font(.caption2).foregroundStyle(Theme.muted).padding(.top, 17)
            }
            .padding(18).frame(maxWidth: .infinity, alignment: .leading)
            .background(Theme.card, in: RoundedRectangle(cornerRadius: 20))
        }.buttonStyle(.plain)
            .accessibilityHint(expanded ? "Hide guidance" : "Show guidance")
    }
    private var timeRange: String {
        let overnight = !LocalTime.calendar(timeZone).isDate(advice.start, inSameDayAs: advice.end)
        return "\(LocalTime.clock(advice.start, in: timeZone)) – \(LocalTime.clock(advice.end, in: timeZone))\(overnight ? " (+1 day)" : "")"
    }
}

@MainActor
struct TripsView: View {
    @EnvironmentObject private var store: TripStore
    @Binding var addingTrip: Bool
    @Binding var selectedTab: Int
    @State private var deleting: Trip?
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 24) {
                Eyebrow(text: "THE WORLD IS WAITING")
                Text("Your journeys").font(.system(size: 36, weight: .medium, design: .rounded))
                if store.trips.isEmpty {
                    ContentUnavailableView("Your next chapter", systemImage: "airplane",
                                           description: Text("Add a flight to create a personalized plan."))
                }
                ForEach(store.trips) { trip in
                    VStack(alignment: .leading, spacing: 14) {
                        HStack {
                            Text(trip.name).font(.headline)
                            Spacer()
                            Button(role: .destructive) { deleting = trip } label: {
                                Image(systemName: "trash").foregroundStyle(Theme.muted)
                            }.accessibilityLabel("Delete \(trip.name)")
                        }
                        Button {
                            store.selectedTripID = trip.id
                            selectedTab = 0
                        } label: { FlightSummary(flight: trip.flight) }
                            .buttonStyle(.plain)
                        Text(trip.flight.arrival < Date() ? "Past journey · view your plan" : "Ready when you are · view your plan")
                            .font(.caption).foregroundStyle(Theme.muted)
                    }
                }
                PrimaryButton(title: "Add a trip", icon: "plus") { addingTrip = true }
            }.padding(22)
        }.foregroundStyle(Theme.text)
            .background(Theme.background).navigationTitle("Trips").navigationBarTitleDisplayMode(.inline)
            .confirmationDialog("Delete this trip?", isPresented: Binding(
                get: { deleting != nil }, set: { if !$0 { deleting = nil } }
            ), titleVisibility: .visible) {
                Button("Delete trip", role: .destructive) {
                    if let trip = deleting { store.delete(trip.id) }
                    deleting = nil
                }
            } message: { Text("This removes the trip and its plan from this device.") }
    }
}
