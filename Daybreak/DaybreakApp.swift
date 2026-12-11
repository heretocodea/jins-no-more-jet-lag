import SwiftUI

@main
@MainActor
struct DaybreakApp: App {
    @StateObject private var store = TripStore()
    var body: some Scene {
        WindowGroup {
            RootView()
                .environmentObject(store)
                .preferredColorScheme(.dark)
                .tint(Theme.lime)
        }
    }
}
