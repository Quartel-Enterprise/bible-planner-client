import XCTest

/// Captures the App Store screenshots of the SwiftUI app (docs/store-listing-screenshots.md). For each language of
/// `locales.tsv` and screen of `screens.tsv`, it launches a Debug build seeded with the sample reading, waits for the
/// screen to settle and writes the whole screen to
/// `$STORE_SCREENSHOTS_OUTPUT/<module>/<slot>/<locale>/<fileName>.png`, where the framing reads it.
/// `scripts/store-screenshots/capture-ios.sh` runs it, once per simulator slot; anything else skips it.
final class StoreScreenshotsUITests: XCTestCase {
    /// Long enough for the seeded screen to load its rows and the narration to reach the second verse.
    private let settleSeconds: UInt32 = 4

    override func setUpWithError() throws {
        // A failed launch must not go on to photograph the wrong screen under the shot's file name.
        continueAfterFailure = false
    }

    func testCaptureStoreScreenshots() throws {
        let environment = ProcessInfo.processInfo.environment
        guard let output = environment["STORE_SCREENSHOTS_OUTPUT"],
              let tables = environment["STORE_SCREENSHOTS_TABLES"],
              let pictures = environment["STORE_SCREENSHOTS_PICTURES"],
              let slot = environment["STORE_SCREENSHOTS_SLOT"] else {
            throw XCTSkip("Run through scripts/store-screenshots/capture-ios.sh")
        }
        // capture-ios.sh always passes the variable, empty when every language is wanted.
        let onlyLocales = (environment["STORE_SCREENSHOTS_LOCALES"] ?? "")
            .split(separator: ",")
            .map { $0.trimmingCharacters(in: .whitespaces) }
            .filter { !$0.isEmpty }
        let locales = try readTable("\(tables)/locales.tsv").filter { row in
            onlyLocales.isEmpty || onlyLocales.contains(row[0])
        }
        // The file names asked for (the README's image takes the plan's two), or every screen when empty.
        let onlyScreens = (environment["STORE_SCREENSHOTS_SCREENS"] ?? "")
            .split(separator: ",")
            .map { $0.trimmingCharacters(in: .whitespaces) }
            .filter { !$0.isEmpty }
        let screens = try readTable("\(tables)/screens.tsv").filter { row in
            onlyScreens.isEmpty || onlyScreens.contains(row[2])
        }
        // Turned before the launch, so the app lays itself out for it from its first frame.
        XCUIDevice.shared.orientation = isLyingDown(slot) ? .landscapeLeft : .portrait

        for locale in locales {
            for screen in screens {
                try capture(screen: screen, locale: locale, slot: slot, pictures: pictures, output: output)
            }
        }
    }

    private func capture(screen: [String], locale: [String], slot: String, pictures: String, output: String) throws {
        let (code, module, fileName, theme) = (screen[0], screen[1], screen[2], screen[3])
        let (tag, appleLanguage, appleLocale) = (locale[0], locale[1], locale[2])
        let app = XCUIApplication()
        app.launchArguments = [
            "-StoreScreenshotsLanguage", tag,
            "-StoreScreenshotsTheme", theme,
            "-StoreScreenshotsScreen", code,
            "-StoreScreenshotsPictures", pictures,
            "-AppleLanguages", "(\(appleLanguage))",
            "-AppleLocale", appleLocale,
        ]
        app.launch()
        if isLyingDown(slot) { waitUntilLyingDown(app, for: "\(fileName) in \(tag)") }
        sleep(settleSeconds)

        let directory = URL(fileURLWithPath: output)
            .appendingPathComponent(module)
            .appendingPathComponent(slot)
            .appendingPathComponent(tag)
        try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        let screenshot = slot == "iphoneduoopen" ? try innerDisplayScreenshot() : XCUIScreen.main.screenshot()
        let isUpright = screenshot.image.size.height > screenshot.image.size.width
        XCTAssertEqual(isUpright, !isLyingDown(slot) && slot != "iphoneduoopen", "\(slot) was captured on its other side")
        let png = isUpright ? screenshot.pngRepresentation : pngAsSeen(screenshot.image)
        try png.write(to: directory.appendingPathComponent("\(fileName).png"))

        let attachment = XCTAttachment(screenshot: screenshot)
        attachment.name = "\(module)/\(slot)/\(tag)/\(fileName)"
        attachment.lifetime = .keepAlways
        add(attachment)
        app.terminate()
    }

    /// The iPad is captured in landscape, as the listing shows it.
    private func isLyingDown(_ slot: String) -> Bool {
        slot.hasPrefix("ipad")
    }

    private func waitUntilLyingDown(_ app: XCUIApplication, for capture: String) {
        let deadline = Date().addingTimeInterval(30)
        // Any of them: the episode player's picture in picture is a window of no size, listed first.
        while !app.windows.allElementsBoundByIndex.contains(where: { $0.frame.width > $0.frame.height }) {
            guard Date() < deadline else {
                XCTFail("The app's window is still upright on an iPad lying down, for \(capture)")
                return
            }
            Thread.sleep(forTimeInterval: 0.25)
        }
    }

    /// The open iPhone Duo draws on its inner display, which XCTest lists as a second screen: the larger of the Duo's
    /// own two. The simulator's resizable scene display, larger still, is left out.
    private func innerDisplayScreenshot() throws -> XCUIScreenshot {
        let screenshots = XCUIScreen.screens.map { $0.screenshot() }.filter { screenshot in
            screenshot.image.cgImage.map { max($0.width, $0.height) <= 2853 } ?? false
        }
        return try XCTUnwrap(
            screenshots.max { $0.image.size.width * $0.image.scale < $1.image.size.width * $1.image.scale },
            "The iPhone Duo has no display to photograph"
        )
    }

    /// The image drawn again the way it is seen: XCTest may hand a screen lying down as upright pixels with a rotation
    /// tag, which the art doesn't read.
    private func pngAsSeen(_ image: UIImage) -> Data {
        let size = CGSize(
            width: (image.size.width * image.scale).rounded(),
            height: (image.size.height * image.scale).rounded()
        )
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        format.opaque = true
        return UIGraphicsImageRenderer(size: size, format: format).pngData { _ in
            image.draw(in: CGRect(origin: .zero, size: size))
        }
    }

    /// The rows of a tab-separated table, without its `#` comment lines.
    private func readTable(_ path: String) throws -> [[String]] {
        try String(contentsOfFile: path, encoding: .utf8)
            .split(separator: "\n")
            .filter { !$0.hasPrefix("#") && !$0.trimmingCharacters(in: .whitespaces).isEmpty }
            .map { $0.split(separator: "\t", omittingEmptySubsequences: false).map(String.init) }
    }
}
