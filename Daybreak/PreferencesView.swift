import SwiftUI

@MainActor
struct PreferencesView: View {
    @EnvironmentObject private var store: TripStore
    @State private var bedtime = 23.0
    @State private var wakeTime = 7.0
    private var editingSleep: Bool {
        bedtime != store.preferences.bedtime || wakeTime != store.preferences.wakeTime
    }
    private var validSleep: Bool {
        var preferences = store.preferences
        preferences.bedtime = bedtime
        preferences.wakeTime = wakeTime
        return preferences.hasValidSleepWindow
    }
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 26) {
                Eyebrow(text: "BUILT AROUND YOU")
                Text("Find your rhythm.").font(.system(size: 36, weight: .medium, design: .rounded))
                Text("Your body clock is personal.\nYour plan should be, too.")
                    .foregroundStyle(Theme.muted)
                VStack(alignment: .leading, spacing: 18) {
                    Label("Your usual sleep", systemImage: "moon.stars").font(.headline)
                    Text("Choose your normal bedtime and wake time at home, not your flight times.")
                        .font(.caption).foregroundStyle(Theme.muted)
                    HStack {
                        sleepPicker("Bedtime", hour: $bedtime)
                        sleepPicker("Wake up", hour: $wakeTime)
                    }
                    if !validSleep {
                        Text("Choose a sleep window of 6–10 hours. Your previous schedule stays active until you save.")
                            .font(.caption).foregroundStyle(Theme.terracotta)
                    }
                    Button {
                        var preferences = store.preferences
                        preferences.bedtime = bedtime
                        preferences.wakeTime = wakeTime
                        store.preferences = preferences
                    } label: {
                        Text(editingSleep ? "Save sleep schedule" : "Sleep schedule saved")
                            .font(.subheadline.weight(.semibold)).foregroundStyle(Theme.accent)
                    }.disabled(!validSleep || !editingSleep)
                    Divider()
                    Picker("Body clock", selection: $store.preferences.chronotype) {
                        ForEach(Chronotype.allCases, id: \.self) { Text($0.rawValue).tag($0) }
                    }
                }.padding(20).background(Theme.card, in: RoundedRectangle(cornerRadius: 22))
                VStack(alignment: .leading, spacing: 18) {
                    Label("An optional helping hand", systemImage: "slider.horizontal.3").font(.headline)
                    Toggle(isOn: $store.preferences.caffeine) {
                        Label("Caffeine advice", systemImage: "cup.and.saucer")
                    }
                    Text("A modest energy boost, with a cutoff to protect sleep. Skip it if caffeine affects you badly or your clinician advises against it.")
                        .font(.caption).foregroundStyle(Theme.muted)
                    Divider()
                    Toggle(isOn: $store.preferences.melatonin) {
                        Label("Melatonin advice", systemImage: "pills")
                    }
                    Text("Optional timing reminders, not dosing instructions. Ask a clinician or pharmacist first, especially if pregnant, breastfeeding, taking medicines, or managing a health condition. Not intended for children.")
                        .font(.caption).foregroundStyle(Theme.muted)
                }.padding(20).background(Theme.card, in: RoundedRectangle(cornerRadius: 22))
                VStack(alignment: .leading, spacing: 14) {
                    Eyebrow(text: "A GENTLER WAY TO TRAVEL")
                    Text("Light is your cue. Sleep is your anchor.").font(.title3.weight(.medium))
                    Text("Jin's No-more-jet-lag gradually moves your routine toward destination time using the time-zone difference and your sleep preferences. It cannot measure your body clock, guarantee faster adjustment, or replace medical advice. You may need more than five days.")
                        .font(.subheadline).foregroundStyle(Theme.muted)
                    Text("Light guidance is not a recommendation for light-box therapy. Seek advice before changing light exposure if you have an eye condition, bipolar disorder, or take photosensitizing medicine.")
                        .font(.caption).foregroundStyle(Theme.muted)
                    Divider()
                    Label("Private by default", systemImage: "lock.shield")
                    Text("Trips and preferences stay on this device. No account, analytics, or network requests. Removing the app removes its local data.")
                        .font(.caption).foregroundStyle(Theme.muted)
                }.padding(20).background(Theme.card, in: RoundedRectangle(cornerRadius: 22))
                SafetyNote()
                Text("Jin's No-more-jet-lag / A FRESH START").font(.system(size: 10, design: .monospaced))
                    .tracking(2).foregroundStyle(Theme.muted).frame(maxWidth: .infinity).padding(.vertical, 12)
            }.padding(22)
        }
        .foregroundStyle(Theme.text)
        .background(Theme.background).navigationTitle("You").navigationBarTitleDisplayMode(.inline)
        .onAppear {
            bedtime = store.preferences.bedtime
            wakeTime = store.preferences.wakeTime
        }
    }
    private func sleepPicker(_ label: String, hour: Binding<Double>) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(label).font(.caption).foregroundStyle(Theme.muted)
            Picker(label, selection: hour) {
                ForEach(0..<48) { value in
                    Text(hourLabel(Double(value) / 2)).tag(Double(value) / 2)
                }
            }.labelsHidden().tint(Theme.accent)
        }.frame(maxWidth: .infinity, alignment: .leading)
    }
    private func hourLabel(_ hour: Double) -> String {
        let whole = Int(hour)
        return "\(whole % 12 == 0 ? 12 : whole % 12):\(hour.truncatingRemainder(dividingBy: 1) == 0 ? "00" : "30") \(whole < 12 ? "AM" : "PM")"
    }
}
