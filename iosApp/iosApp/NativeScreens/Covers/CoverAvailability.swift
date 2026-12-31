import Observation
import Shared

/// Whether each cover has files on the device, as the last read of them said. A screen asks it before its first frame,
/// so a book without a cover starts with its icon instead of an empty tile that shrinks to it.
@Observable
final class CoverAvailability {
    static let shared = CoverAvailability()

    private var missing: Set<CoverKey> = []
    /// The books' covers come in one pack, so when one has no files a cover nobody asked about yet has none either.
    private var kindsMissing: Set<CoverKind> = []
    /// Not observed: a cover found where it was expected changes nothing on the screen.
    @ObservationIgnored private var present: Set<CoverKey> = []

    func isMissing(_ cover: CoverKey) -> Bool {
        let isKindMissing = kindsMissing.contains(cover.kind)
        return missing.contains(cover) || isKindMissing && !present.contains(cover)
    }

    /// Touches what the screens observe only when it changes, since that draws every cover's view again.
    @MainActor
    func update(_ cover: CoverKey, isAvailable: Bool) {
        if isAvailable {
            present.insert(cover)
            if missing.contains(cover) { missing.remove(cover) }
            if kindsMissing.contains(cover.kind) { kindsMissing.remove(cover.kind) }
        } else {
            present.remove(cover)
            if !missing.contains(cover) { missing.insert(cover) }
            if !kindsMissing.contains(cover.kind) { kindsMissing.insert(cover.kind) }
        }
    }
}
