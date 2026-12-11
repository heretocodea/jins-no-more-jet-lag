import SwiftUI

@MainActor
final class TripStore: ObservableObject {
    @Published var trips: [Trip] { didSet { save() } }
    @Published var preferences: Preferences { didSet { save() } }
    @Published var selectedTripID: UUID? { didSet { save() } }
    @Published var storageWarning: String?
    private let defaults: UserDefaults
    private let key = "daybreak.state.v1"

    private struct State: Codable {
        var trips: [Trip]
        var preferences: Preferences
        var selectedTripID: UUID?
    }
    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
        trips = []
        preferences = Preferences()
        if let data = defaults.data(forKey: key) {
            do {
                let state = try JSONDecoder().decode(State.self, from: data)
                trips = state.trips
                preferences = state.preferences.hasValidSleepWindow ? state.preferences : Preferences()
                selectedTripID = state.selectedTripID
            } catch {
                storageWarning = "Saved trips could not be read. The original data is retained until you make a change."
            }
        }
    }
    var selectedTrip: Trip? { trips.first { $0.id == selectedTripID } ?? trips.first }
    func add(_ trip: Trip) {
        trips.append(trip)
        trips.sort { $0.flight.departure < $1.flight.departure }
        selectedTripID = trip.id
    }
    func delete(_ id: UUID) {
        trips.removeAll { $0.id == id }
        if selectedTripID == id { selectedTripID = trips.first?.id }
    }
    private func save() {
        do {
            let data = try JSONEncoder().encode(State(trips: trips, preferences: preferences, selectedTripID: selectedTripID))
            defaults.set(data, forKey: key)
        } catch {
            storageWarning = "Your changes could not be saved. Keep the app open and try again."
        }
    }
}
