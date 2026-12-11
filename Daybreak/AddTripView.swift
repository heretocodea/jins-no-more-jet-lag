import SwiftUI

@MainActor
struct AddTripView: View {
    @EnvironmentObject private var store: TripStore
    @Environment(\.dismiss) private var dismiss
    let onAdded: () -> Void
    @State private var origin = Airport.all[0]
    @State private var destination = Airport.all[1]
    @State private var departure = Date().addingTimeInterval(3 * 86400)
    @State private var arrival = Date().addingTimeInterval(3 * 86400 + 7 * 3600)
    @State private var query = ""
    @State private var number = ""
    @State private var tripName = ""
    @State private var manual = false
    @State private var searched = false
    @State private var selectedFlight: Flight?
    @State private var results: [Flight] = []
    @State private var error: String?
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 22) {
                    Eyebrow(text: "LESS JET LAG. MORE JOURNEY.")
                    Text(selectedFlight == nil ? "Where to next?" : "Make it yours.")
                        .font(.system(size: 34, weight: .medium, design: .rounded))
                    if let flight = selectedFlight {
                        confirmation(flight)
                    } else {
                        searchForm
                    }
                }.padding(22)
            }
            .foregroundStyle(Theme.text)
            .background(Theme.background)
            .navigationTitle("New trip").navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                if selectedFlight != nil {
                    ToolbarItem(placement: .topBarTrailing) { Button("Back") { selectedFlight = nil } }
                }
            }
        }
    }

    private var searchForm: some View {
        VStack(alignment: .leading, spacing: 20) {
            Picker("Entry mode", selection: $manual) {
                Text("Search samples").tag(false)
                Text("Enter a flight").tag(true)
            }.pickerStyle(.segmented)
            VStack(spacing: 16) {
                airportPicker("From", selection: $origin)
                Divider()
                airportPicker("To", selection: $destination)
                Divider()
                DatePicker(manual ? "Departure (local)" : "Departure date", selection: $departure,
                           displayedComponents: manual ? [.date, .hourAndMinute] : [.date])
                    .environment(\.timeZone, origin.timeZone)
                Text("Departure times are local to \(origin.city).").font(.caption).foregroundStyle(Theme.muted)
                if manual {
                    DatePicker("Arrival (local)", selection: $arrival, displayedComponents: [.date, .hourAndMinute])
                        .environment(\.timeZone, destination.timeZone)
                    Text("Arrival times are local to \(destination.city). Check the arrival date, especially across the date line.")
                        .font(.caption).foregroundStyle(Theme.muted)
                    TextField("Flight number, e.g. BA 178", text: $number)
                        .textInputAutocapitalization(.characters).autocorrectionDisabled()
                } else {
                    TextField("Sample flight number (optional)", text: $query)
                        .textInputAutocapitalization(.characters).autocorrectionDisabled()
                }
            }.padding(20).background(Theme.card, in: RoundedRectangle(cornerRadius: 20))
            if let error { Text(error).font(.caption).foregroundStyle(Theme.terracotta) }
            PrimaryButton(title: manual ? "Continue" : "Search sample flights",
                          icon: manual ? "arrow.right" : "magnifyingglass") {
                error = nil
                guard origin != destination else { error = "Choose different departure and arrival airports."; return }
                if manual {
                    guard !number.trimmingCharacters(in: .whitespaces).isEmpty else {
                        error = "Enter your flight number."; return
                    }
                    guard arrival > departure, arrival.timeIntervalSince(departure) <= 36 * 3600 else {
                        error = "Arrival must be after departure, with a flight duration of 36 hours or less. Check both local dates."; return
                    }
                    selectedFlight = Flight(number: number.trimmingCharacters(in: .whitespaces),
                                            origin: origin, destination: destination,
                                            departure: departure, arrival: arrival)
                } else {
                    results = SampleFlights.search(origin: origin, destination: destination,
                                                   date: departure, query: query.trimmingCharacters(in: .whitespaces))
                    searched = true
                }
            }
            if !manual {
                Label("Sample flights only. These are fictional schedules, not live availability. For a real journey, enter the times from your ticket.", systemImage: "info.circle")
                    .font(.caption).foregroundStyle(Theme.muted)
                if searched {
                    HStack {
                        Eyebrow(text: "SAMPLE RESULTS")
                        Spacer()
                        Text("\(results.count) flights").font(.caption).foregroundStyle(Theme.muted)
                    }
                    if results.isEmpty {
                        ContentUnavailableView.search(text: query)
                    }
                    ForEach(results) { flight in
                        Button { selectedFlight = flight } label: {
                            VStack(alignment: .leading, spacing: 8) {
                                FlightSummary(flight: flight)
                                Label("Select \(flight.number)", systemImage: "arrow.right")
                                    .font(.caption.weight(.semibold)).foregroundStyle(Theme.accent).padding(.leading, 8)
                            }
                        }.buttonStyle(.plain)
                    }
                }
            }
        }
        .onChange(of: origin) { _, _ in resetSearch() }
        .onChange(of: destination) { _, _ in resetSearch() }
        .onChange(of: departure) { _, _ in resetSearch() }
        .onChange(of: query) { _, _ in resetSearch() }
        .onChange(of: manual) { _, _ in resetSearch() }
    }
    private func resetSearch() { searched = false; results = []; error = nil }
    private func airportPicker(_ label: String, selection: Binding<Airport>) -> some View {
        Picker(label, selection: selection) {
            ForEach(Airport.all) { airport in Text(airport.label).tag(airport) }
        }.tint(Theme.accent)
    }
    private func confirmation(_ flight: Flight) -> some View {
        VStack(alignment: .leading, spacing: 22) {
            FlightSummary(flight: flight)
            VStack(alignment: .leading, spacing: 14) {
                Eyebrow(text: "NAME YOUR JOURNEY")
                TextField("\(flight.destination.city) getaway", text: $tripName)
                    .font(.headline)
                Divider()
                Text("Your plan uses your usual sleep times and preferences from You.")
                    .font(.subheadline).foregroundStyle(Theme.muted)
                Toggle("Caffeine advice", isOn: $store.preferences.caffeine)
                Toggle("Melatonin advice", isOn: $store.preferences.melatonin)
                Text("Both are optional. Melatonin advice is only for adults who have discussed its suitability with a clinician or pharmacist.")
                    .font(.caption).foregroundStyle(Theme.muted)
            }.padding(20).background(Theme.card, in: RoundedRectangle(cornerRadius: 20))
            Label("Two days before departure, arrival day, and five days after. Longer shifts may take more time to adjust.", systemImage: "calendar")
                .font(.subheadline).foregroundStyle(Theme.muted)
            PrimaryButton(title: "Create my plan", icon: "sparkles") {
                let name = tripName.trimmingCharacters(in: .whitespacesAndNewlines)
                store.add(Trip(flight: flight, name: name.isEmpty ? "\(flight.destination.city) getaway" : name))
                onAdded()
                dismiss()
            }
            SafetyNote()
        }
    }
}
