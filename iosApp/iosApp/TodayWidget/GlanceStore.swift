import Foundation

/// The file the app leaves what the widgets draw in, inside the App Group both belong to.
///
/// A build signed without the group, or not signed at all, has no such folder: the app then writes nothing, and the
/// widgets show what they show before the app is first opened.
enum GlanceStore<Glance: DatedGlance> {
    private static var fileURL: URL? {
        guard let group = Bundle.main.object(forInfoDictionaryKey: "AppGroupIdentifier") as? String else { return nil }
        return FileManager.default
            .containerURL(forSecurityApplicationGroupIdentifier: group)?
            .appendingPathComponent("glances.json")
    }

    static func read() -> [Glance] {
        guard let fileURL, let data = try? Data(contentsOf: fileURL) else { return [] }
        return (try? JSONDecoder().decode([Glance].self, from: data)) ?? []
    }

    /// Returns whether the widgets have something new to draw: the system grants few reloads a day.
    static func write(_ glances: [Glance]) -> Bool {
        guard let fileURL, glances != read(), let data = try? JSONEncoder().encode(glances) else { return false }
        return (try? data.write(to: fileURL, options: .atomic)) != nil
    }
}
