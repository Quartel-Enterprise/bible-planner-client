import Shared

/// The text of the sheet to get the phone app, in the in-app language.
struct MobileAppText: Equatable, LocalizedStringTable {
    static let table = "MobileApp"

    let localization: NativeLocalization
}
