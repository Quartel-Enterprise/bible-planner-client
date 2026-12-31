import Foundation
import Lottie
import os
import Shared

/// Names a cover: which book's, and in which shape.
struct CoverKey: Hashable {
    let book: BookId
    let kind: CoverKind

    var name: String {
        "\(kind.name)/\(book.name)"
    }
}

/// A cover's files: the one in its own colors, and the grey one under it, which a series' cover doesn't have.
final class CoverArt: Sendable {
    let colored: LottieAnimation
    let hasGrey: Bool
    /// Tells these files from newer ones of the same cover.
    let fingerprint: Int
    private let greyFile: OSAllocatedUnfairLock<GreyFile>

    private enum GreyFile: Sendable {
        case json(String?)
        case parsed(LottieAnimation?)
    }

    /// The last ones read, for a view that takes the place of another of the same cover.
    private nonisolated(unsafe) static let recent: NSCache<NSNumber, CoverArt> = {
        let cache = NSCache<NSNumber, CoverArt>()
        cache.countLimit = 12
        return cache
    }()

    /// Nil when the file can't be read. Slow for a list's scroll (some 150 KB of JSON): never on the main thread.
    static func read(coloredJson: String, greyJson: String?) -> CoverArt? {
        let key = NSNumber(value: coloredJson.hashValue)
        if let art = recent.object(forKey: key) { return art }
        let art = CoverArt(coloredJson: coloredJson, greyJson: greyJson)
        if let art { recent.setObject(art, forKey: key) }
        return art
    }

    private init?(coloredJson: String, greyJson: String?) {
        guard let colored = Self.parse(coloredJson) else { return nil }
        self.colored = colored
        hasGrey = greyJson != nil
        fingerprint = coloredJson.hashValue
        greyFile = OSAllocatedUnfairLock(initialState: .json(greyJson))
    }

    /// Parsed the first time a player needs it, as slowly as the other one: a still makes its grey out of its colors.
    func grey() -> LottieAnimation? {
        greyFile.withLock { file in
            switch file {
            case let .parsed(animation):
                return animation
            case let .json(json):
                let animation = json.flatMap(Self.parse)
                file = .parsed(animation)
                return animation
            }
        }
    }

    private static func parse(_ json: String) -> LottieAnimation? {
        do {
            return try LottieAnimation.from(data: Data(json.utf8))
        } catch {
            dlog("Failed to read a cover: \(error)", tag: "COVERS")
            return nil
        }
    }
}

/// What a read of a cover's files found.
enum CoverRead {
    /// Not on the device, at least not yet.
    case missing
    /// On the device, and no drawing comes out of them.
    case unreadable
    case drawable(CoverArt)

    var art: CoverArt? {
        if case let .drawable(art) = self { art } else { nil }
    }

    var isUnreadable: Bool {
        if case .unreadable = self { true } else { false }
    }
}

/// Follows the files of one cover while something near the screen draws it.
final class CoverArtWatch {
    private var cover: NativeCover?
    private var filesWatch: (any Watch)?
    private var parsing: DispatchWorkItem?
    /// Goes up with each change of the files, so only the last one is told, and none after the cover left.
    private var revision = 0
    /// One file at a time: a screen of covers read together would take every core from the scroll that brings them.
    private static let queue = DispatchQueue(label: "covers.files", qos: .userInitiated)

    /// `onChange` gets each read of the files, on the main thread.
    init(_ key: CoverKey, onChange: @escaping @MainActor (CoverRead) -> Void) {
        // Koin only fails here on a wiring bug; the screen then shows its icon.
        guard let cover = try? NativeCover(bookId: key.book, kind: key.kind) else {
            Task { @MainActor in
                CoverAvailability.shared.update(key, isAvailable: false)
                onChange(.missing)
            }
            return
        }
        self.cover = cover
        filesWatch = cover.filesWatcher.observe { [weak self] files in
            guard let self else { return }
            parsing?.cancel()
            revision += 1
            let revision = revision
            let coloredJson = files.coloredJson
            let greyJson = files.greyJson
            let work = DispatchWorkItem { [weak self] in
                let read = Self.read(coloredJson: coloredJson, greyJson: greyJson)
                DispatchQueue.main.async {
                    guard self?.revision == revision else { return }
                    CoverAvailability.shared.update(key, isAvailable: read.art != nil)
                    onChange(read)
                }
            }
            parsing = work
            Self.queue.async(execute: work)
        }
    }

    private static func read(coloredJson: String?, greyJson: String?) -> CoverRead {
        guard let coloredJson else { return .missing }
        return CoverArt.read(coloredJson: coloredJson, greyJson: greyJson).map(CoverRead.drawable) ?? .unreadable
    }

    func cancel() {
        revision += 1
        parsing?.cancel()
        filesWatch?.cancel()
        cover?.clear()
        filesWatch = nil
        cover = nil
    }

    deinit {
        cancel()
    }
}
